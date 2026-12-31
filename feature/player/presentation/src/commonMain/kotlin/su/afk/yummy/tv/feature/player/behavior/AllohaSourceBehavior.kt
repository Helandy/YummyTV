package su.afk.yummy.tv.feature.player.behavior

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.domain.player.model.alloha.AllohaAudioTrack
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.handler.PlayerAllohaRecoveryHandler
import su.afk.yummy.tv.feature.player.handler.PlayerAllohaTrackPreferenceHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamLoadResult
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.host.PlayerStreamLoadRequest
import su.afk.yummy.tv.feature.player.utils.activeBalancerName
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.awaitOnline
import su.afk.yummy.tv.feature.player.utils.isAudioOutputErrorCode
import su.afk.yummy.tv.feature.player.utils.isDecoderErrorCode
import su.afk.yummy.tv.feature.player.utils.recoveryFailureSummary
import su.afk.yummy.tv.feature.player.utils.withAllohaAudio

/**
 * Поведение Alloha: открытая по HTTP сессия с прямыми CDN-URL, восстановление воспроизведения
 * свежей сессией и запомненный выбор аудиодорожки/субтитров.
 *
 * Сессия активируется только при успешном резолве, а перед каждой новой попыткой восстановления
 * закрывается: ссылки живут не вечно, и ошибка воспроизведения лечится открытием новой сессии.
 */
internal class AllohaSourceBehavior(
    private val recovery: PlayerAllohaRecoveryHandler,
    private val trackPreference: PlayerAllohaTrackPreferenceHandler,
    private val analytics: PlayerAnalytics,
    private val connectivity: NetworkConnectivityMonitor,
) : PlayerSourceBehavior {

    private lateinit var host: PlayerSourceHost
    private var recoveryJob: Job? = null

    override val isRecovering: Boolean get() = recovery.isRecovering

    override val retryAttempts: Int get() = recovery.retryCount

    override fun attach(host: PlayerSourceHost) {
        this.host = host
    }

    override fun handles(state: PlayerState.State): Boolean = !state.isOfflinePlayback && state.isAllohaSource()

    override fun onPlaybackError(event: PlayerState.Event.PlaybackError): Boolean {
        if (event.errorCode.isDecoderErrorCode() || event.errorCode.isAudioOutputErrorCode()) return false
        recovery.lastFailure = event.recoveryFailureSummary()
        recovery.lastXVd = event.xVd
        if (event.xVd.equals(X_VD_CLIENT_BLOCKED, ignoreCase = true)) {
            // CDN явно заблокировал клиента/IP: быстрые переоткрытия сессии только усугубят блок.
            // Сразу сдаёмся и предлагаем сменить плеер или озвучку.
            host.cancelStreamLoad()
            recoveryJob?.cancel()
            giveUpRecovery(
                attempts = recovery.retryCount,
                positionMs = event.positionMs.takeIf { it > 0L } ?: host.state.playbackPositionMs,
            )
            return true
        }
        if (recovery.isRecovering) {
            analytics.debugLog {
                "Ignoring duplicate Alloha playback error during fresh-session recovery " +
                    "positionMs=${event.positionMs.coerceAtLeast(0L)}"
            }
            return true
        }
        startRecovery(
            positionMs = event.positionMs,
            selectedQuality = host.state.selectedQuality,
            immediate = false,
        )
        return true
    }

    override fun onRetryRequested(): Boolean {
        val state = host.state
        startRecovery(
            positionMs = state.playbackPositionMs.takeIf { it > 0L } ?: state.resumeFromMs,
            selectedQuality = state.selectedQuality,
            immediate = true,
        )
        return true
    }

    override fun onPlaybackRecovered() {
        analytics.debugLog {
            "Background Alloha playback recovery ready " +
                "positionMs=${host.state.playbackPositionMs.coerceAtLeast(0L)}"
        }
    }

    override fun onPlaybackPositionChanged(positionMs: Long) {
        if (recovery.isRecovering && positionMs > 0L) {
            recovery.positionMs = positionMs
        }
    }

    override fun keepsStreamWhileResolving(): Boolean = recovery.isRecovering && host.state.streamUrl != null

    override fun recoveryResumePositionMs(): Long? = recovery.positionMs.takeIf { recovery.isRecovering && it > 0L }

    override fun retriesFailedResolve(): Boolean {
        if (!recovery.isRecovering || !handles(host.state)) return false
        recovery.lastFailure = RESOLVE_FAILED_SUMMARY
        recovery.lastXVd = null
        // Провал резолва во время восстановления считается такой же попыткой, как ошибка
        // воспроизведения: бюджет [PlayerAllohaRecoveryHandler.MAX_ATTEMPTS] общий, после его
        // исчерпания scheduleFreshAttempt покажет ошибку и подсказку сменить плеер/озвучку.
        scheduleFreshAttempt(immediate = false)
        return true
    }

    override fun onStreamResolved(
        result: PlayerStreamLoadResult.State,
        failed: Boolean,
    ): Boolean {
        val completed = recovery.isRecovering && handles(host.state)
        val attempts = recovery.complete()
        recoveryJob?.cancel()
        if (completed) {
            if (failed) {
                analytics.debugLog { "Background Alloha playback recovery failed attempts=$attempts" }
            } else {
                analytics.debugLog {
                    "Background Alloha playback recovery stream resolved " +
                        "attempts=$attempts " +
                        "positionMs=${result.state.resumeFromMs.coerceAtLeast(0L)}"
                }
            }
        }
        return completed
    }

    override suspend fun afterStreamApplied(result: PlayerStreamLoadResult.State) {
        if (host.state.isAllohaSource()) {
            restoreTrackPreference(
                audioTracks = result.state.allohaAudioTracks,
                subtitles = result.state.allohaSubtitles,
            )
        }
    }

    override fun reset() {
        recovery.reset()
        recoveryJob?.cancel()
    }

    /** Идущее восстановление подхватит выбранное качество; живой WS обновит `resolution`. */
    fun onQualitySelected(quality: String) {
        if (recovery.isRecovering) {
            recovery.selectedQuality = quality
        } else if (handles(host.state)) {
            AllohaEdgeHash.onTrackChanged?.invoke(quality, null)
        }
    }

    fun onAudioTrackSelected(
        audioId: String,
        positionMs: Long,
    ) {
        val position = positionMs.coerceAtLeast(0L)
        // Same loaded stream, different dubbing ladder - no re-extraction, like quality.
        val updated = host.state.withAllohaAudio(audioId) ?: return
        host.update {
            (withAllohaAudio(audioId) ?: this).copy(resumeFromMs = position, playbackPositionMs = position)
        }
        AllohaEdgeHash.onTrackChanged?.invoke(updated.selectedQuality, audioId)
        saveAudioPreference(audioId)
    }

    fun onSubtitleSelected(
        index: Int?,
        positionMs: Long,
    ) {
        val validIndex = index?.takeIf { it in host.state.allohaSubtitles.indices }
        val position = positionMs.coerceAtLeast(0L)
        // Субтитры живут в MediaItem, поэтому смена пересобирает поток: продолжаем с той же точки.
        host.update {
            copy(
                selectedAllohaSubtitleIndex = validIndex,
                resumeFromMs = position,
                playbackPositionMs = position,
            )
        }
        saveSubtitlePreference(validIndex)
    }

    private fun startRecovery(
        positionMs: Long,
        selectedQuality: String?,
        immediate: Boolean,
    ) {
        host.cancelStreamLoad()
        recoveryJob?.cancel()
        val resumePosition = positionMs.coerceAtLeast(0L)
        recovery.start(resumePosition, selectedQuality)
        host.changePlayerHint.cancel()
        host.update {
            copy(
                playerError = null,
                kodikBlockedError = null,
                resumeFromMs = resumePosition,
                playbackPositionMs = resumePosition,
                isPlaybackRecovering = true,
                showChangePlayerHint = false,
            )
        }
        // Если восстановление затянулось дольше [RECOVERY_HINT_DELAY_MS] - предлагаем юзеру
        // сменить плеер/озвучку, не дожидаясь исчерпания попыток.
        host.changePlayerHint.start(RECOVERY_HINT_DELAY_MS) { recovery.isRecovering }
        analytics.debugLog {
            "Starting fresh Alloha playback recovery positionMs=$resumePosition " +
                "quality=${selectedQuality ?: "auto"}"
        }
        scheduleFreshAttempt(immediate = immediate)
    }

    private fun scheduleFreshAttempt(immediate: Boolean) {
        recoveryJob?.cancel()
        if (!recovery.canRetry()) {
            giveUpRecovery(
                attempts = PlayerAllohaRecoveryHandler.MAX_ATTEMPTS,
                positionMs = host.state.playbackPositionMs,
            )
            return
        }
        val iframeUrl = activeIframeUrl(host.state)
        val attempt = recovery.nextAttempt()
        val delayMs = if (immediate) 0L else recovery.backoffDelayMs(attempt)
        recoveryJob = host.scope.launch {
            if (delayMs > 0L) delay(delayMs)
            // Без сети свежая сессия заведомо не откроется и лишь сожжёт бюджет попыток.
            if (!connectivity.isOnline.value) {
                analytics.debugLog { "Alloha recovery waits for network" }
                connectivity.awaitOnline(NETWORK_WAIT_TIMEOUT_MS)
            }
            if (
                activeIframeUrl(host.state) == iframeUrl &&
                handles(host.state) &&
                recovery.isRecovering
            ) {
                analytics.debugLog {
                    "Opening fresh Alloha playback session " +
                        "attempt=$attempt/${PlayerAllohaRecoveryHandler.MAX_ATTEMPTS} " +
                        "delayMs=$delayMs positionMs=${recovery.positionMs}"
                }
                host.loadStream(
                    PlayerStreamLoadRequest(
                        refreshSourcesOnFailure = false,
                        forceRefresh = true,
                        selectedQualityOverride = recovery.selectedQuality,
                    ),
                )
            }
        }
    }

    private fun giveUpRecovery(
        attempts: Int,
        positionMs: Long,
    ) {
        val lastFailure = recovery.lastFailure
        val lastXVd = recovery.lastXVd
        val isBlockedByCdn = lastXVd.isAllohaCdnBlock()
        val giveUpMessage = if (lastXVd.equals(X_VD_CLIENT_BLOCKED, ignoreCase = true) && attempts == 0) {
            "Alloha playback blocked by CDN (client_blocked)"
        } else {
            "Alloha playback recovery giving up after $attempts attempts"
        }
        val diagSummary = AllohaEdgeHash.diagnosticSummary()
        val detailedCause = listOfNotNull(lastFailure, "diag=$diagSummary").joinToString(" ")
        if (lastFailure == RESOLVE_FAILED_SUMMARY) {
            // Свежая сессия не открылась: причина (404 «серии нет», сеть, TLS) уже учтена
            // `player_stream_resolve_failed` и решено, ошибка это или состояние контента.
            // Второй non-fatal на тот же сбой только раздувал error-лог.
            analytics.eventRecoveryGaveUp(
                state = host.state,
                message = giveUpMessage,
                errorType = ALLOHA_RECOVERY_EXHAUSTED_ERROR_TYPE,
                positionMs = positionMs,
                retryAttempts = attempts,
                errorCause = detailedCause,
            )
        } else {
            analytics.eventAllohaRecoveryExhausted(
                state = host.state,
                message = giveUpMessage,
                errorType = ALLOHA_RECOVERY_EXHAUSTED_ERROR_TYPE,
                positionMs = positionMs,
                retryAttempts = attempts,
                // Код исходной ошибки + X-VD + снимок живой сессии — в cause, а не в errorCode:
                // сетевые коды в errorCode глушатся аналитикой, и отчёт об исчерпании пропал бы целиком.
                errorCause = detailedCause,
            )
        }
        recovery.reset()
        host.changePlayerHint.cancel()
        host.update {
            copy(
                isPlaybackRecovering = false,
                showChangePlayerHint = true,
                playerError = if (isBlockedByCdn) host.allohaBlockedErrorMessage() else host.streamErrorMessage(),
            )
        }
    }

    /**
     * Применяет ранее сохранённый выбор аудиодорожки/субтитров Alloha (по [PlayerAllohaTrackPreferenceHandler])
     * к только что распарсенным спискам, если он отличается от дефолта экстрактора.
     */
    private suspend fun restoreTrackPreference(
        audioTracks: List<AllohaAudioTrack>,
        subtitles: List<AllohaSubtitleTrack>,
    ) {
        if (audioTracks.isEmpty() && subtitles.isEmpty()) return
        val match = trackPreference.findMatch(
            animeId = host.state.animeId,
            dubbing = activeDubbingName(host.state),
            player = activeBalancerName(host.state),
            audioTracks = audioTracks,
            subtitles = subtitles,
        ) ?: return

        val audioId = match.audioId
        if (audioId != null && audioId != host.state.selectedAllohaAudioId) {
            val updated = host.state.withAllohaAudio(audioId)
            host.update { withAllohaAudio(audioId) ?: this }
            AllohaEdgeHash.onTrackChanged?.invoke(updated?.selectedQuality, audioId)
        }

        if (match.applySubtitleChange && match.subtitleIndex != host.state.selectedAllohaSubtitleIndex) {
            val index = match.subtitleIndex
            host.update {
                copy(selectedAllohaSubtitleIndex = index?.takeIf { it in subtitles.indices })
            }
        }
    }

    /** Запоминает выбранную пользователем аудиодорожку Alloha для текущей озвучки тайтла. */
    private fun saveAudioPreference(audioId: String) {
        val state = host.state
        val label = state.allohaAudioTracks.firstOrNull { it.id == audioId }?.label ?: return
        val animeId = state.animeId
        val dubbing = activeDubbingName(state)
        val player = activeBalancerName(state)
        host.scope.launch {
            trackPreference.saveAudioSelection(
                animeId = animeId,
                dubbing = dubbing,
                player = player,
                audioLabel = label,
            )
        }
    }

    /** Запоминает выбор субтитров Alloha (или их отключение) для текущей озвучки тайтла. */
    private fun saveSubtitlePreference(index: Int?) {
        val state = host.state
        val subtitle = index?.let { state.allohaSubtitles.getOrNull(it) }
        val animeId = state.animeId
        val dubbing = activeDubbingName(state)
        val player = activeBalancerName(state)
        host.scope.launch {
            trackPreference.saveSubtitleSelection(
                animeId = animeId,
                dubbing = dubbing,
                player = player,
                subtitleLanguage = subtitle?.language,
                subtitleLabel = subtitle?.label,
                subtitleOff = index == null,
            )
        }
    }

    private companion object {
        fun PlayerState.State.isAllohaSource(): Boolean =
            activeBalancerName(this).contains(ALLOHA_PLAYER_NAME, ignoreCase = true)

        private const val ALLOHA_PLAYER_NAME = "alloha"
        private const val ALLOHA_RECOVERY_EXHAUSTED_ERROR_TYPE = "alloha_recovery_exhausted"
        private const val RESOLVE_FAILED_SUMMARY = "resolve_failed"
        private const val X_VD_CLIENT_BLOCKED = "client_blocked"
        private const val X_VD_SESSION_BLOCKED = "session_blocked"
        private const val RECOVERY_HINT_DELAY_MS = 15_000L

        // Дольше не ждём: монитор может ошибаться (VPN, captive portal), а попытка всё равно честно упадёт.
        private const val NETWORK_WAIT_TIMEOUT_MS = 30_000L

        private fun String?.isAllohaCdnBlock(): Boolean = equals(X_VD_CLIENT_BLOCKED, ignoreCase = true) ||
            equals(X_VD_SESSION_BLOCKED, ignoreCase = true)
    }
}
