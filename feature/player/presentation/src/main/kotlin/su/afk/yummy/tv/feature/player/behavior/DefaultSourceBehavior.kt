package su.afk.yummy.tv.feature.player.behavior

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.domain.player.usecase.PurgePlayerPlaybackCacheUseCase
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackRetryHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamLoadResult
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.host.PlayerStreamLoadRequest
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.availableFailoverHost
import su.afk.yummy.tv.feature.player.utils.awaitOnline
import su.afk.yummy.tv.feature.player.utils.isAudioOutputErrorCode
import su.afk.yummy.tv.feature.player.utils.isDecoderErrorCode
import su.afk.yummy.tv.feature.player.utils.streamHost
import su.afk.yummy.tv.feature.player.utils.withFailoverHost
import javax.inject.Inject

/**
 * Поведение онлайн-источников без собственной сессии (Kodik, VK, CVH, Rutube, …).
 *
 * Тихий повтор воспроизведения: держим плеер и последний кадр на экране (без оверлея
 * «Получаем поток») и молча перерезолвим источник. Новый поток подменяет старый с той же позиции.
 * До [PlayerPlaybackRetryHandler.MAX_ATTEMPTS] раз, дальше — оверлей ошибки.
 */
internal class DefaultSourceBehavior @Inject constructor(
    private val retry: PlayerPlaybackRetryHandler,
    private val analytics: PlayerAnalytics,
    private val purgePlaybackCache: PurgePlayerPlaybackCacheUseCase,
    private val connectivity: NetworkConnectivityMonitor,
) : PlayerSourceBehavior {

    private lateinit var host: PlayerSourceHost
    private var retryJob: Job? = null

    /** Идёт тихий перерезолв: старый поток остаётся на экране, пока не придёт новый. */
    private var recovering = false

    override val isRecovering: Boolean get() = recovering

    /** Сколько тихих повторов потрачено в текущем сеансе — для аналитики финальной ошибки. */
    override val retryAttempts: Int get() = retry.attempts

    override var sourceRefreshes: Int = 0
        private set

    override var hostFailovers: Int = 0
        private set

    /** Iframe на момент первого перезапроса `/videos` в сеансе; null — перезапросов не было. */
    private var iframeBeforeRefresh: String? = null

    override val iframeChanged: Boolean
        get() = iframeBeforeRefresh?.let { it != activeIframeUrl(host.state) } == true

    override fun attach(host: PlayerSourceHost) {
        this.host = host
    }

    override fun handles(state: PlayerState.State): Boolean = !state.isOfflinePlayback

    override fun onPlaybackError(event: PlayerState.Event.PlaybackError): Boolean {
        // Отголосок упавшего потока, пока резолвится новый: попытка уже потрачена.
        if (recovering) return true
        // Ретраи и перерезолв декодеру и сбою AudioTrack не помогут: сразу показываем ошибку.
        if (event.errorCode.isDecoderErrorCode() || event.errorCode.isAudioOutputErrorCode()) return false
        analytics.debugLog {
            "Playback error code=${event.errorCode} http=${event.httpStatusCode} " +
                "cause=${event.cause} " +
                "host=${host.state.streamUrl?.streamHost()} quality=${host.state.selectedQuality} " +
                "positionMs=${event.positionMs} attempts=${retry.attempts}"
        }
        // Узел CDN отказал, а подпись от узла не зависит: переезжаем на резервный узел на месте.
        // Выше бюджета повторов — это не повтор того же ресурса, а переход на живой узел, и стоит
        // он одного пересоздания media item вместо двух запросов к балансеру.
        if (event.httpStatusCode in FAILOVER_HTTP_CODES) {
            host.state.availableFailoverHost()?.let { failoverHost ->
                applyHostFailover(failoverHost)
                return true
            }
        }
        if (!retry.canRetry()) return false
        if (event.errorCode in MALFORMED_STREAM_CODES) {
            scheduleSourceRefreshAttempt()
        } else {
            scheduleRetryAttempt()
        }
        return true
    }

    override fun onPlaybackStalled(): Boolean {
        if (recovering) return true
        if (!retry.canRetry()) return false
        analytics.debugLog {
            "Playback stalled positionMs=${host.state.playbackPositionMs.coerceAtLeast(0L)}"
        }
        scheduleRetryAttempt()
        return true
    }

    override fun onPlaybackRecovered() {
        analytics.debugLog {
            "Silent playback retry recovered " +
                "positionMs=${host.state.playbackPositionMs.coerceAtLeast(0L)}"
        }
    }

    override fun onPlaybackReady() {
        // Успешный старт - бюджет тихих повторов освобождается для нового сеанса.
        retry.reset()
        resetSourceRefreshes()
    }

    override fun keepsStreamWhileResolving(): Boolean = recovering && host.state.streamUrl != null

    override fun retriesFailedResolve(): Boolean {
        if (!recovering || !retry.canRetry()) return false
        scheduleRetryAttempt()
        return true
    }

    override fun onStreamResolved(result: PlayerStreamLoadResult.State, failed: Boolean): Boolean {
        val completed = recovering
        recovering = false
        return completed
    }

    override fun reset() {
        recovering = false
        retry.reset()
        resetSourceRefreshes()
        retryJob?.cancel()
    }

    private fun resetSourceRefreshes() {
        sourceRefreshes = 0
        hostFailovers = 0
        iframeBeforeRefresh = null
    }

    /** Общая часть тихого повтора: тратит попытку и прячет оверлей, оставляя последний кадр. */
    private fun beginSilentRecovery(): Int {
        retryJob?.cancel()
        val attempt = retry.next()
        recovering = true
        host.update {
            copy(
                playerError = null,
                isPlaybackRecovering = true,
                showChangePlayerHint = false,
            )
        }
        // Затянувшийся тихий ретрай — предлагаем сменить плеер/озвучку, не дожидаясь исчерпания попыток.
        host.changePlayerHint.start(RECOVERY_HINT_DELAY_MS) { recovering }
        return attempt
    }

    /**
     * Переезд на резервный узел CDN без перерезолва: подменяем хост в ссылках, которые уже лежат в
     * состоянии. Новый URL сам заставит сервис пересобрать media item, поэтому `retryKey` не
     * трогаем — он нужен, когда ссылка не изменилась. Подробности и замеры — `docs/cvh-player.md`.
     *
     * `recovering` не выставляем: восстановления, которое надо дожидаться, здесь нет — поток
     * подменён сразу, и следующая ошибка должна обрабатываться как новая.
     */
    private fun applyHostFailover(failoverHost: String) {
        retryJob?.cancel()
        hostFailovers++
        analytics.debugLog {
            "CDN host failover -> $failoverHost failovers=$hostFailovers " +
                "quality=${host.state.selectedQuality}"
        }
        host.update { withFailoverHost(failoverHost) }
        // В кэше резолва остались ссылки на отказавший узел: следующий вход поднял бы их снова.
        host.invalidateStreamCache()
    }

    /**
     * Повреждённый контейнер: повтор того же iframe упирается в тот же файл, поэтому заново
     * запрашиваем `/videos` (свежий iframe) и перерезолвим поток с тем же качеством.
     *
     * Первым в серии повторов выбрасываем дисковый кэш воспроизведения: испорченные байты лежат
     * под стабильным ключом и отдаются из кэша при любом перерезолве и смене узла, так что без
     * очистки повтор упирается в них же. Дальше в той же серии кэш не трогаем: он уже наполнен
     * по сети, и повторная очистка ничего не изменит.
     */
    private fun scheduleSourceRefreshAttempt() {
        val attempt = beginSilentRecovery()
        if (iframeBeforeRefresh == null) iframeBeforeRefresh = activeIframeUrl(host.state)
        sourceRefreshes++
        analytics.debugLog {
            "Silent playback retry with /videos refresh attempt=$attempt/" +
                "${PlayerPlaybackRetryHandler.MAX_ATTEMPTS} refreshes=$sourceRefreshes"
        }
        val purgeCache = sourceRefreshes == 1
        retryJob = host.scope.launch {
            if (!host.state.isOfflinePlayback) {
                if (purgeCache) purgeStreamingCache()
                host.refreshSourcesAndReloadStream()
            }
        }
    }

    private suspend fun purgeStreamingCache() {
        runCatching { purgePlaybackCache() }
            .onSuccess { result ->
                analytics.debugLog {
                    "Playback cache purged entries=${result.entries} bytes=${result.bytes}" +
                        result.largest.joinToString(separator = "") { entry ->
                            "\n  key=${entry.key} cached=${entry.cachedBytes} " +
                                "length=${entry.contentLength} spans=${entry.spans} " +
                                "range=${entry.fromPosition}..${entry.toPosition}"
                        }
                }
            }
            .onFailure { error ->
                if (error is CancellationException) throw error
                analytics.debugLog { "Playback cache purge failed error=$error" }
            }
    }

    private fun scheduleRetryAttempt() {
        val iframeUrl = activeIframeUrl(host.state)
        val attempt = beginSilentRecovery()
        analytics.debugLog {
            "Silent playback retry attempt=$attempt/${PlayerPlaybackRetryHandler.MAX_ATTEMPTS}"
        }
        retryJob = host.scope.launch {
            // Без сети повтор лишь сожжёт бюджет попыток и ударит по балансеру: ждём сеть (ограниченно).
            // При живой сети ожидания нет — re-resolve стартует сразу, без искусственной задержки,
            // чтобы видимый простой складывался только из resolve+rebuild.
            awaitConnectivity()
            if (
                activeIframeUrl(host.state) == iframeUrl &&
                !host.state.isOfflinePlayback
            ) {
                // retryKey не трогаем: старый URL мёртв, а ViewModel сам пересоберёт MediaItem
                // после резолва (completedRecovery в applyResolvedStream).
                host.loadStream(
                    PlayerStreamLoadRequest(
                        refreshSourcesOnFailure = true,
                        selectedQualityOverride = host.state.selectedQuality,
                        forceRefresh = true,
                    ),
                )
            }
        }
    }

    private suspend fun awaitConnectivity() {
        if (connectivity.isOnline.value) return
        analytics.debugLog { "Silent retry waits for network" }
        connectivity.awaitOnline(NETWORK_WAIT_TIMEOUT_MS)
    }

    private companion object {
        private const val RECOVERY_HINT_DELAY_MS = 10_000L

        // Дольше не ждём: монитор может ошибаться (VPN, captive portal), а повтор всё равно честно упадёт.
        private const val NETWORK_WAIT_TIMEOUT_MS = 30_000L

        // Повреждённый контейнер/манифест: тот же URL заведомо отдаст то же самое.
        private val MALFORMED_STREAM_CODES = setOf(
            "ERROR_CODE_PARSING_CONTAINER_MALFORMED",
            "ERROR_CODE_PARSING_MANIFEST_MALFORMED",
        )

        // Отказ узла CDN: okcdn отвечает 400 на подпись, которую сам же выдал, при живом сроке
        // действия — та же подпись на резервном узле работает. 404/410 сюда не входят: это
        // «файла нет», и там нужен настоящий перерезолв, а не другой узел.
        private val FAILOVER_HTTP_CODES = setOf(400, 403)
    }
}
