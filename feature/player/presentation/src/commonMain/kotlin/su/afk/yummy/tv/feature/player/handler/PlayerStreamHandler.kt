package su.afk.yummy.tv.feature.player.handler

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.ResolveDetail
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.anime.isContinueWatchingProgress
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.alloha.AllohaAudioTrack
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.domain.player.usecase.ForgetExtraSourceSelectionUseCase
import su.afk.yummy.tv.domain.player.usecase.GetWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.InvalidatePlayerStreamCacheUseCase
import su.afk.yummy.tv.domain.player.usecase.ReleasePlayerStreamSessionsUseCase
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.mapper.failedStepTextRes
import su.afk.yummy.tv.feature.player.mapper.resolveProblemText
import su.afk.yummy.tv.feature.player.model.PlayerServers
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_audio_output_error
import su.afk.yummy.tv.feature.player.resources.player_decoder_error
import su.afk.yummy.tv.feature.player.resources.player_no_connection
import su.afk.yummy.tv.feature.player.resources.player_quality_auto
import su.afk.yummy.tv.feature.player.resources.player_stream_error
import su.afk.yummy.tv.feature.player.resources.player_unsupported
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationPolicy
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.isAudioOutputErrorCode
import su.afk.yummy.tv.feature.player.utils.isDecoderErrorCode
import su.afk.yummy.tv.feature.player.utils.playbackQualities
import su.afk.yummy.tv.feature.player.utils.qualityHeight
import su.afk.yummy.tv.feature.player.utils.toMessage
import su.afk.yummy.tv.feature.player.utils.toText

/** Resolves the active player iframe into a playable stream and presentation-ready stream errors. */
internal class PlayerStreamHandler(
    private val getWatchProgress: GetWatchProgressUseCase,
    private val settingsStore: PlayerSettingsStore,
    resolvePlayerStream: ResolvePlayerStreamUseCase,
    private val invalidatePlayerStreamCache: InvalidatePlayerStreamCacheUseCase,
    private val releasePlayerStreamSessions: ReleasePlayerStreamSessionsUseCase,
    private val forgetExtraSourceSelection: ForgetExtraSourceSelectionUseCase,
    private val strings: StringProvider,
    private val connectivity: NetworkConnectivityMonitor,
) {
    private val resolution = StreamResolutionHandler(resolvePlayerStream)

    suspend fun rememberServer(server: String) = settingsStore.setLastMovyServer(server)

    /** Забывает закэшированный поток источника: его ссылки ведут на отказавший узел CDN. */
    fun invalidateCache(iframeUrl: String) = invalidatePlayerStreamCache(iframeUrl)

    /** Закрывает живые сессии источников (сокет и отчёты Alloha) при уходе из плеера. */
    fun releaseSessions() = releasePlayerStreamSessions()

    /** Источник модуля забывает выбор пользователя для видео; `true` — поток нужно перезагрузить. */
    fun forgetSourceSelection(iframeUrl: String): Boolean = forgetExtraSourceSelection(iframeUrl)

    suspend fun resolve(
        state: PlayerState.State,
        pendingResumeMs: Long?,
        selectedQualityOverride: String? = null,
        forceRefresh: Boolean = false,
        onStatus: (PlayerStreamResolveStatus) -> Unit = {},
        onDetail: (ResolveDetail) -> Unit = {},
        positionMs: () -> Long = { 0L },
        durationMs: () -> Long = { 0L },
    ): PlayerStreamResult = coroutineScope {
        val iframeUrl = activeIframeUrl(state)
        // Started before the extraction is awaited: neither depends on it, so a DataStore read and
        // a Room read overlap the network instead of queueing behind it.
        // Адаптивный режим стартует с лучшего не выше выбранного качества (оно же потолок политики);
        // «Лучшее» в нём означает потолок по умолчанию.
        val preferredHeightAsync = async {
            val preferred = settingsStore.preferredVideoQuality.first().height
            if (settingsStore.adaptiveVideoQualityEnabled.first()) {
                preferred ?: QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT
            } else {
                preferred
            }
        }
        val resumeAsync = async {
            pendingResumeMs ?: loadResumePosition(state.animeId, activeEpisode(state))
        }

        val result = resolution.resolve(
            iframeUrl,
            strings.getString(Res.string.player_quality_auto),
            forceRefresh,
            onStatus,
            onDetail,
            positionMs,
            durationMs,
        )
        when (result) {
            is PlayerStreamResolveResult.Stream -> buildResolvedStream(
                state = state,
                iframeUrl = iframeUrl,
                result = result,
                selectedQualityOverride = selectedQualityOverride,
                resumeContext = Triple(preferredHeightAsync.await(), resumeAsync.await(), pendingResumeMs != null),
            )

            is PlayerStreamResolveResult.KodikBlocked -> {
                PlayerStreamResult.KodikBlocked(message = result.toMessage(strings))
            }

            is PlayerStreamResolveResult.Unavailable -> {
                PlayerStreamResult.PlayerError(
                    message = result.toMessage(strings),
                    reason = PlayerStreamResult.REASON_UNAVAILABLE,
                    detail = result.cause?.name,
                )
            }

            is PlayerStreamResolveResult.Failed -> {
                PlayerStreamResult.PlayerError(
                    message = streamFailureMessage(),
                    reason = PlayerStreamResult.REASON_FAILED,
                    detail = result.reason,
                )
            }

            PlayerStreamResolveResult.Unsupported -> {
                PlayerStreamResult.PlayerError(
                    message = strings.getString(Res.string.player_unsupported),
                    reason = PlayerStreamResult.REASON_UNSUPPORTED,
                )
            }
        }
    }

    private suspend fun buildResolvedStream(
        state: PlayerState.State,
        iframeUrl: String,
        result: PlayerStreamResolveResult.Stream,
        selectedQualityOverride: String?,
        resumeContext: Triple<Int?, Long?, Boolean>,
    ): PlayerStreamResult.Stream {
        val (preferredHeight, resumePosition, consumedPendingResume) = resumeContext
        val servers = if (result.serverQualities.isEmpty()) {
            null
        } else {
            val preferred = settingsStore.lastMovyServer.first()
            val selected = preferred?.takeIf { it in result.serverQualities }
                ?: result.serverQualities.entries.firstOrNull { it.value == result.qualities }?.key
                ?: result.serverQualities.keys.first()
            PlayerServers(result.serverQualities, selected)
        }
        val qualities = servers?.let { it.streams.getValue(it.selected) }
            ?: playbackQualities(result.url, result.qualities)
        val selectedQuality = selectedQualityOverride
            ?.takeIf { quality -> qualities?.containsKey(quality) == true }
            ?: selectedQuality(qualities, preferredHeight)
        rememberAnime4kDubbing(state, iframeUrl)
        return PlayerStreamResult.Stream(
            url = servers?.let { it.streams.getValue(it.selected).values.last() } ?: result.url,
            headers = result.headers,
            servers = servers,
            qualities = qualities,
            selectedQuality = selectedQuality,
            resumeFromMs = resumePosition ?: 0L,
            consumedPendingResume = consumedPendingResume,
            allohaAudioTracks = result.allohaAudioTracks,
            selectedAllohaAudioId = result.selectedAllohaAudioId,
            allohaSubtitles = result.allohaSubtitles,
            defaultSubtitleIndex = result.defaultSubtitleIndex,
            failoverHost = result.failoverHost,
            sourceLabel = result.sourceLabel,
        )
    }

    /** Запоминает озвучку 4K у тайтла: следующий заход через этот источник начнётся с неё. */
    private suspend fun rememberAnime4kDubbing(
        state: PlayerState.State,
        iframeUrl: String,
    ) {
        if (state.animeId <= 0 || !iframeUrl.startsWith(ANIME4K_URL_PREFIX, ignoreCase = true)) return
        val dubbing = activeDubbingName(state).trim().takeIf { it.isNotEmpty() } ?: return
        settingsStore.setAnime4kDubbing(state.animeId, dubbing)
    }

    /** Без сети «смените плеер/озвучку» вводит в заблуждение, а детали исключения — технический шум. */
    private fun streamFailureMessage(): String = strings.getString(
        if (connectivity.isOffline.value) Res.string.player_no_connection else Res.string.player_stream_error,
    )

    /**
     * Делает из общей ошибки понятную: что именно не так (код ответа, обрыв, сбой разбора) и на каком шаге.
     * Для общих сбоев ([replaceGenericMessage]) заменяет типовую фразу, для остальных дописывает под ней.
     * Без сети остаётся «нет соединения».
     */
    fun withFailedStep(
        message: String,
        step: PlayerStreamResolveStatus?,
        details: List<ResolveDetail> = emptyList(),
        replaceGenericMessage: Boolean = false,
        technicalReason: String? = null,
    ): String {
        if (step == null || connectivity.isOffline.value) return message
        val problem = resolveProblemText(strings, step, details)
        return buildString {
            if (problem != null && replaceGenericMessage) {
                append(problem)
            } else {
                append(message)
                append("\n")
                append(problem ?: strings.getString(step.failedStepTextRes()))
            }
            // Последние запросы: по ним видно, какой хост молчит или отвечает ошибкой.
            details.takeLast(FAILED_STEP_DETAILS).forEach { append("\n").append(it.toText()) }
            technicalReason?.trim()?.takeIf {
                it.isNotEmpty()
            }?.let { append("\n").append(it.take(TECHNICAL_REASON_MAX)) }
        }
    }

    fun playbackErrorMessage(
        message: String,
        errorCode: String? = null,
    ): String {
        if (connectivity.isOffline.value) return strings.getString(Res.string.player_no_connection)
        val detail = message.trim().takeIf { it.isNotBlank() }
        val code = errorCode?.trim()?.takeIf { it.isNotBlank() && it != detail }
        return buildString {
            append(
                strings.getString(
                    when {
                        errorCode.isDecoderErrorCode() -> Res.string.player_decoder_error
                        errorCode.isAudioOutputErrorCode() -> Res.string.player_audio_output_error
                        else -> Res.string.player_stream_error
                    },
                ),
            )
            if (detail != null) {
                append("\n")
                append(detail)
            }
            if (code != null) {
                append("\n")
                append(code)
            }
        }
    }

    private suspend fun loadResumePosition(
        animeId: Int,
        episode: String,
    ): Long? {
        val progress = getWatchProgress(animeId, episode) ?: return null
        return progress.positionMs.takeIf { progress.isContinueWatchingProgress() }
    }

    private fun selectedQuality(
        qualities: LinkedHashMap<String, String>?,
        preferredHeight: Int?,
    ): String? {
        if (preferredHeight == null) return null
        val available = qualities
            ?.keys
            ?.mapNotNull { label -> label.qualityHeight()?.let { height -> label to height } }
            .orEmpty()
        if (available.isEmpty()) return null
        return available.firstOrNull { (_, height) -> height == preferredHeight }?.first
            ?: available
                .filter { (_, height) -> height < preferredHeight }
                .maxByOrNull { (_, height) -> height }
                ?.first
            ?: available.maxByOrNull { (_, height) -> height }?.first
    }

    private companion object {
        const val ANIME4K_URL_PREFIX = "source://anime4k/"
        const val FAILED_STEP_DETAILS = 3
        const val TECHNICAL_REASON_MAX = 120
    }
}

/** Result of resolving the currently selected player source. */
internal sealed interface PlayerStreamResult {
    data class Stream(
        val url: String,
        val headers: Map<String, String>,
        val qualities: LinkedHashMap<String, String>?,
        val servers: PlayerServers? = null,
        val selectedQuality: String?,
        val resumeFromMs: Long,
        val consumedPendingResume: Boolean,
        val allohaAudioTracks: List<AllohaAudioTrack> = emptyList(),
        val selectedAllohaAudioId: String? = null,
        val allohaSubtitles: List<AllohaSubtitleTrack> = emptyList(),
        /** Резервный узел CDN для этих же ссылок; null — переезжать некуда. */
        val failoverHost: String? = null,
        /** Подпись источника для чипа озвучки (название раздачи); null — показывается имя озвучки. */
        val sourceLabel: String? = null,
        val defaultSubtitleIndex: Int? = null,
    ) : PlayerStreamResult

    data class KodikBlocked(val message: String) : PlayerStreamResult
    data class PlayerError(
        val message: String,
        val reason: String,
        /** Техническая причина отказа источника: уходит только в аналитику, не в UI. */
        val detail: String? = null,
    ) : PlayerStreamResult

    companion object {
        const val REASON_EXCEPTION = "exception"
        const val REASON_FAILED = "failed"
        const val REASON_KODIK_BLOCKED = "kodik_blocked"
        const val REASON_UNSUPPORTED = "unsupported"
        const val REASON_UNAVAILABLE = "unavailable"
    }
}
