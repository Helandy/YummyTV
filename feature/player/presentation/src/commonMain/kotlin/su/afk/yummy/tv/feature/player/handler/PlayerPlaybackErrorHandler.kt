package su.afk.yummy.tv.feature.player.handler

import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.behavior.DefaultSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.PlayerSourceBehavior
import su.afk.yummy.tv.feature.player.delegate.PlayerPreferencesBinder
import su.afk.yummy.tv.feature.player.host.PlayerChangePlayerHint
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_download_corrupted
import su.afk.yummy.tv.feature.player.resources.player_local_file_access_denied
import su.afk.yummy.tv.feature.player.resources.player_stream_error
import su.afk.yummy.tv.feature.player.resources.player_toast_decoder_may_struggle
import su.afk.yummy.tv.feature.player.resources.player_toast_quality_fallback
import su.afk.yummy.tv.feature.player.resources.player_toast_video_enhancement_overload
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeQuality
import su.afk.yummy.tv.feature.player.utils.isAudioOutputErrorCode
import su.afk.yummy.tv.feature.player.utils.isDecoderErrorCode
import su.afk.yummy.tv.feature.player.utils.isServerTimeout
import su.afk.yummy.tv.feature.player.utils.lowerQualityLabel
import su.afk.yummy.tv.feature.player.utils.streamQualities

/**
 * Обрабатывает ошибки воспроизведения, зависания, восстановление после сбоев и автопонижение качества.
 */
internal class PlayerPlaybackErrorHandler(
    private val sourceStreamHandler: PlayerSourceStreamHandler,
    private val preferences: PlayerPreferencesBinder,
    private val strings: StringProvider,
    private val analytics: PlayerAnalytics,
    private val defaultSource: DefaultSourceBehavior,
    private val sourceBehaviors: List<PlayerSourceBehavior>,
    private val changePlayerHint: PlayerChangePlayerHint,
    private val connectivity: NetworkConnectivityMonitor,
    private val host: PlayerSourceHost,
    private val currentState: () -> PlayerState.State,
    private val updateState: (PlayerState.State.() -> PlayerState.State) -> Unit,
    private val emitEffect: (PlayerState.Effect) -> Unit,
    private val activeSourceBehavior: () -> PlayerSourceBehavior?,
    private val changeServer: (server: String?, positionMs: Long) -> Boolean,
    private val reloadWithQuality: (quality: String, positionMs: Long) -> Unit,
) {
    private var decoderStruggleWarned = false

    fun onPlaybackError(event: PlayerState.Event.PlaybackError) {
        val state = currentState()
        val handledByFailover = state.servers != null && event.isServerTimeout() &&
            changeServer(null, event.positionMs)
        if (handledByFailover || activeSourceBehavior()?.onPlaybackError(event) == true) return

        // Тихие ретраи исчерпаны (или offline) — сейчас юзеру показывается окно
        // «повторить/сменить». Логируем именно здесь, а не на каждую ошибку плеера,
        // чтобы не репортить транзиентные сбои, которые сами починились ретраем.
        // После перезагрузки источника ошибка может прилететь до seek'а на позицию
        // (currentPosition = 0) — тогда берём последнюю известную позицию.
        val errorPositionMs = event.positionMs.takeIf { it > 0L } ?: state.playbackPositionMs
        logPlaybackErrorAnalytics(state, event, errorPositionMs)
        defaultSource.reset()
        changePlayerHint.cancel()
        // Скачанная серия читается без сети: ошибка тут — битый или неполный кэш, а не плеер.
        // Локальный content:// с SecurityException — истёк временный грант от файлового менеджера.
        val errorMessage = when {
            state.isOfflinePlayback && !state.isLocalFile ->
                strings.getString(Res.string.player_download_corrupted)

            state.isLocalFile && event.errorType == PlayerAnalytics.SECURITY_EXCEPTION_TYPE ->
                strings.getString(Res.string.player_local_file_access_denied)

            else ->
                sourceStreamHandler.playbackErrorMessage(
                    message = event.message,
                    errorCode = event.errorCode,
                )
        }
        // Понижение качества видео не починит сбой AudioTrack на устройстве.
        val fallbackQuality = if (event.errorCode.isAudioOutputErrorCode()) null else qualityFallbackTarget()
        if (fallbackQuality != null) {
            // Ретраи исчерпаны, а качеством ниже поток может пойти: пробуем его сами,
            // иначе при обычной (не декодерной) ошибке видео просто недоступно.
            // Метка «качество выбрано вручную» из ChangeQualityAfterError здесь нужна:
            // адаптация не должна тут же вернуть качество, на котором поток упал.
            updateState { copy(qualityFallbackEpisode = activeEpisode(currentState())) }
            emitEffect(
                PlayerState.Effect.ShowToast(
                    strings.getString(Res.string.player_toast_quality_fallback, fallbackQuality),
                ),
            )
            analytics.eventQualityAutoFallback(
                animeId = state.animeId,
                animeName = state.animeTitle,
                fromQuality = activeQuality(state),
                quality = fallbackQuality,
            )
            reloadWithQuality(fallbackQuality, errorPositionMs)
        } else {
            updateState {
                copy(
                    streamUrl = null,
                    streamFailoverHost = null,
                    isPlaybackRecovering = false,
                    decoderErrorMessage = errorMessage.takeIf {
                        event.errorCode.isDecoderErrorCode() && !isOfflinePlayback
                    },
                    playerError = errorMessage,
                    showChangePlayerHint = false,
                )
            }
        }
    }

    fun onPlaybackEndedWithError(event: PlayerState.Event.PlaybackEndedWithError) {
        analytics.eventEndOfStreamError(
            state = currentState(),
            errorCode = event.errorCode,
            message = event.message,
            errorCause = event.cause,
            positionMs = event.positionMs,
            durationMs = event.durationMs,
        )
        // Конец эпизода уже обрабатывает UI; тихие ретраи этого потока ему только мешают.
        sourceBehaviors.forEach { it.reset() }
        changePlayerHint.cancel()
    }

    fun onPlaybackStalled(event: PlayerState.Event.PlaybackStalled) {
        if (changeServer(null, currentState().playbackPositionMs)) return
        val handled = activeSourceBehavior()?.onPlaybackStalled() == true
        if (!handled && event.hasCdnMirrors) {
            changePlayerHint.cancel()
            updateState {
                copy(
                    playerError = strings.getString(Res.string.player_stream_error),
                    isPlaybackRecovering = false,
                    showChangePlayerHint = false,
                )
            }
        }
    }

    fun onPlaybackReady() {
        sourceBehaviors.forEach { it.onPlaybackReady() }
        if (currentState().qualityFallbackEpisode != null) {
            updateState { copy(qualityFallbackEpisode = null) }
        }
        if (currentState().isPlaybackRecovering && sourceBehaviors.none { it.isRecovering }) {
            (activeSourceBehavior() ?: defaultSource).onPlaybackRecovered()
            updateState { copy(isPlaybackRecovering = false) }
        }
    }

    fun onVideoEnhancementOverloaded() {
        if (currentState().videoEnhancementMode == VideoEnhancementMode.OFF) return
        emitEffect(
            PlayerState.Effect.ShowToast(
                message = strings.getString(Res.string.player_toast_video_enhancement_overload),
                long = true,
            ),
        )
        preferences.setVideoEnhancementMode(host, VideoEnhancementMode.OFF)
    }

    fun onDecoderMayStruggle() {
        // Одно предупреждение на экран плеера: смена серии/качества не должна повторять его.
        if (decoderStruggleWarned) return
        decoderStruggleWarned = true
        emitEffect(PlayerState.Effect.ShowToast(strings.getString(Res.string.player_toast_decoder_may_struggle)))
    }

    private fun logPlaybackErrorAnalytics(
        state: PlayerState.State,
        event: PlayerState.Event.PlaybackError,
        errorPositionMs: Long,
    ) {
        if (event.errorCode.isDecoderErrorCode()) {
            // Декодер устройства — не баг приложения: обычное событие, не non-fatal.
            analytics.eventDecoderError(
                state = state,
                message = event.message,
                errorCode = event.errorCode,
                errorType = event.errorType,
                positionMs = errorPositionMs,
                errorCause = event.cause,
            )
        } else if (event.errorCode.isAudioOutputErrorCode()) {
            // Сбой AudioTrack (AudioFlinger / HDMI-выход устройства) — не баг приложения:
            // обычное событие, не non-fatal.
            analytics.eventAudioOutputError(
                state = state,
                message = event.message,
                errorCode = event.errorCode,
                errorType = event.errorType,
                positionMs = errorPositionMs,
                errorCause = event.cause,
            )
        } else {
            analytics.eventPlaybackError(
                state = state,
                message = event.message,
                errorCode = event.errorCode,
                errorType = event.errorType,
                positionMs = errorPositionMs,
                retryAttempts = defaultSource.retryAttempts,
                errorCause = event.cause,
                sourceRefreshes = defaultSource.sourceRefreshes,
                iframeChanged = defaultSource.iframeChanged,
                hostFailovers = defaultSource.hostFailovers,
                throwable = event.throwable,
            )
        }
    }

    /**
     * Качество ниже текущего, на которое стоит перейти после ошибки воспроизведения, или `null`:
     * нет качества ниже, оффлайн/нет сети, либо в этой серии такой шаг уже был.
     */
    private fun qualityFallbackTarget(): String? {
        val state = currentState()
        if (state.isOfflinePlayback || state.qualityFallbackEpisode == activeEpisode(state)) return null
        if (connectivity.isOffline.value) return null
        return lowerQualityLabel(streamQualities(state).keys, activeQuality(state))
    }
}
