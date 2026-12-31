package su.afk.yummy.tv.feature.player

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.analytics.utils.analyticsType
import su.afk.yummy.tv.core.model.error.isReportableError
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.core.model.settings.PlayerZoomLevel
import su.afk.yummy.tv.feature.player.handler.PlayerStreamResult
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.utils.activeBalancerName
import su.afk.yummy.tv.feature.player.utils.activeDubbingEpisodes
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activePlayerId
import su.afk.yummy.tv.feature.player.utils.activeVideoId
import su.afk.yummy.tv.feature.player.utils.formatPlaybackTimecode
import su.afk.yummy.tv.feature.player.utils.isNetworkResolveFailure
import su.afk.yummy.tv.feature.player.utils.normalizedSourceSelection
import su.afk.yummy.tv.feature.player.utils.streamHost

private data class PlayerAnalyticsSource(
    val animeId: Int,
    val animeName: String,
    val videoId: Int,
    val playerId: Int?,
    val episode: String,
    val balancer: String,
    val dubbing: String,
)

internal class PlayerAnalytics(private val tracker: AnalyticsTracker) {
    // Silent retries (Alloha recovery, playback retry) re-resolve the same episode/dubbing/player
    // repeatedly, calling eventStreamResolveFailed on every attempt. Without this, a source that
    // stays broken floods non-fatal reporting with identical reports. Only the first failure per
    // source combo is reported; a successful resolve clears it so a later failure reports again.
    private var lastReportedStreamFailureSource: PlayerAnalyticsSource? = null

    // Pressing "Retry" repeatedly on a blocked Alloha stream exhausts recovery each time at the
    // same source/episode. Report the first exhaustion as non-fatal and downgrade duplicates to
    // eventRecoveryGaveUp until playback starts again.
    private var lastReportedAllohaExhaustedSource: PlayerAnalyticsSource? = null

    /** Отладочная диагностика плеера: пишется только debug-трекером, в прод-аналитику не уходит. */
    fun debugLog(message: () -> String) {
        tracker.log(DEBUG_LOG_TAG, message = message)
    }

    /**
     * Пользователь открыл экран плеера.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventScreenOpened(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_SCREEN_OPENED, playerParams(animeId, animeName))
    }

    /**
     * Пользователь повторил загрузку потока в плеере.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRetryStream(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_RETRY_STREAM_SELECTED, playerParams(animeId, animeName))
    }

    /**
     * Пользователь открыл оценку тайтла из плеера.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventRateTitle(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_RATE_TITLE_SELECTED, playerParams(animeId, animeName))
    }

    /** Пользователь открыл управление уведомлениями о новых сериях из плеера. */
    fun eventManageSubscriptions(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_MANAGE_SUBSCRIPTIONS_SELECTED, playerParams(animeId, animeName))
    }

    /**
     * Пользователь открыл тайтл из плеера.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventOpenDetails(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_DETAILS_SELECTED, playerParams(animeId, animeName))
    }

    /**
     * Пользователь перешел к предыдущему эпизоду в плеере.
     *
     * Параметры: anime_id, anime_name.
     */
    fun eventPrevEpisode(
        animeId: Int,
        animeName: String? = null,
    ) {
        tracker.track(EVENT_PREVIOUS_EPISODE_SELECTED, playerParams(animeId, animeName))
    }

    /**
     * Пользователь перешел к следующему эпизоду в плеере.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, source.
     */
    fun eventNextEpisode(
        state: PlayerState.State,
        source: PlayerNextEpisodeSource,
    ) {
        tracker.track(
            EVENT_NEXT_EPISODE_SELECTED,
            sourceParams(state.analyticsSource()) + analyticsParamsOf(
                PARAM_SOURCE to source.analyticsValue(),
            ),
        )
    }

    /**
     * Пользователь досмотрел эпизод до watched-порога.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, position_ms,
     * duration_ms, has_next_episode.
     */
    fun eventEpisodeCompleted(
        state: PlayerState.State,
        positionMs: Long,
        durationMs: Long,
    ) {
        tracker.track(
            EVENT_EPISODE_COMPLETED,
            sourceParams(state.analyticsSource()) + analyticsParamsOf(
                PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                PARAM_DURATION_MS to durationMs.coerceAtLeast(0L),
                PARAM_HAS_NEXT_EPISODE to state.hasNextEpisode(),
            ),
        )
    }

    /**
     * Пользователь дошел до физического конца эпизода.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, position_ms,
     * duration_ms, has_next_episode.
     */
    fun eventEpisodeFullyCompleted(
        state: PlayerState.State,
        positionMs: Long,
        durationMs: Long,
    ) {
        tracker.track(
            EVENT_EPISODE_FULLY_COMPLETED,
            sourceParams(state.analyticsSource()) + analyticsParamsOf(
                PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                PARAM_DURATION_MS to durationMs.coerceAtLeast(0L),
                PARAM_HAS_NEXT_EPISODE to state.hasNextEpisode(),
            ),
        )
    }

    /**
     * Пользователь выбрал озвучку в плеере.
     *
     * Параметры: anime_id, anime_name, video_id, episode, player, dubbing, index, position_ms.
     */
    fun eventDubbingSelected(
        state: PlayerState.State,
        index: Int,
        positionMs: Long,
    ) {
        tracker.track(
            EVENT_DUBBING_SELECTED,
            sourceParams(state.analyticsSource()) + analyticsParamsOf(
                PARAM_INDEX to index,
                PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
            ),
        )
    }

    /**
     * Пользователь выбрал балансер в плеере.
     *
     * Параметры: anime_id, anime_name, video_id, episode, player, dubbing, index, position_ms.
     */
    fun eventBalancerSelected(
        state: PlayerState.State,
        index: Int,
        positionMs: Long,
    ) {
        tracker.track(
            EVENT_BALANCER_SELECTED,
            sourceParams(state.analyticsSource()) + analyticsParamsOf(
                PARAM_INDEX to index,
                PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
            ),
        )
    }

    /**
     * Пользователь выбрал качество видео в плеере.
     *
     * Параметры: anime_id, anime_name, quality.
     */
    fun eventQualitySelected(
        animeId: Int,
        quality: String,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_QUALITY_SELECTED,
            playerParams(animeId, animeName) + analyticsParamsOf(PARAM_QUALITY to quality),
        )
    }

    /**
     * Пользователь выбрал скорость воспроизведения в плеере.
     *
     * Параметры: anime_id, anime_name, speed.
     */
    fun eventSpeedSelected(
        animeId: Int,
        speed: Float,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_SPEED_SELECTED,
            playerParams(animeId, animeName) + analyticsParamsOf(PARAM_SPEED to speed),
        )
    }

    /**
     * Пользователь выбрал режим масштабирования видео в плеере.
     *
     * Параметры: anime_id, anime_name, mode.
     */
    fun eventResizeModeSelected(
        animeId: Int,
        mode: PlayerResizeMode,
        animeName: String? = null,
    ) {
        tracker.track(
            eventName = EVENT_RESIZE_MODE_SELECTED,
            params = playerParams(animeId, animeName) + analyticsParamsOf(PARAM_MODE to mode.name.lowercase()),
        )
    }

    /**
     * Пользователь выбрал уровень зума видео в плеере.
     *
     * Параметры: anime_id, anime_name, level.
     */
    fun eventZoomLevelSelected(
        animeId: Int,
        level: PlayerZoomLevel,
        animeName: String? = null,
    ) {
        tracker.track(
            eventName = EVENT_ZOOM_LEVEL_SELECTED,
            params = playerParams(animeId, animeName) + analyticsParamsOf(PARAM_LEVEL to level.name.lowercase()),
        )
    }

    /**
     * Ошибка воспроизведения в плеере.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing,
     * error_code, error_type, error_message, error_cause, retry_attempts, stream_host, quality,
     * source_refreshes, iframe_changed, position, position_ms.
     */
    fun eventPlaybackError(
        state: PlayerState.State,
        message: String,
        errorCode: String?,
        errorType: String?,
        positionMs: Long,
        retryAttempts: Int = 0,
        errorCause: String? = null,
        sourceRefreshes: Int = 0,
        iframeChanged: Boolean = false,
        hostFailovers: Int = 0,
        throwable: Throwable? = null,
    ) {
        // Ошибки сети — ожидаемый транзиентный кейс, не засоряем крэш-репортинг.
        if (errorCode in IGNORED_ERROR_CODES) return
        // Истёкший временный URI-грант внешнего файлового менеджера — не баг приложения.
        if (state.isLocalFile && errorType == SECURITY_EXCEPTION_TYPE) return
        val source = state.analyticsSource()
        val errorMessage = message.analyticsMessage()
        tracker.reportError(
            groupIdentifier = EVENT_PLAYER_ERROR,
            message = playerErrorReportMessage(
                eventName = EVENT_PLAYER_ERROR,
                source = source,
                extras = analyticsParamsOf(
                    PARAM_ERROR_CODE to errorCode,
                    PARAM_ERROR_TYPE to errorType,
                    PARAM_ERROR_MESSAGE to errorMessage,
                    PARAM_ERROR_CAUSE to errorCause,
                    PARAM_RETRY_ATTEMPTS to retryAttempts,
                    PARAM_STREAM_HOST to state.streamUrl?.streamHost(),
                    PARAM_QUALITY to state.selectedQuality,
                    PARAM_SOURCE_REFRESHES to sourceRefreshes,
                    PARAM_IFRAME_CHANGED to iframeChanged.takeIf { sourceRefreshes > 0 },
                    PARAM_HOST_FAILOVERS to hostFailovers.takeIf { it > 0 },
                    PARAM_POSITION to positionMs.formatPlaybackTimecode(),
                    PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                ),
            ),
            throwable = throwable?.takeIf { it.isReportableError() }
                ?: syntheticPlayerError(
                    eventName = EVENT_PLAYER_ERROR,
                    message = errorMessage ?: message,
                ),
        )
    }

    /**
     * Декодер устройства не справился с потоком (MediaCodecVideoRenderer и др.). Это свойство
     * устройства и качества, а не баг приложения: обычное событие, а не non-fatal.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, error_code,
     * error_type, error_message, error_cause, quality, position, position_ms.
     */
    fun eventDecoderError(
        state: PlayerState.State,
        message: String,
        errorCode: String?,
        errorType: String?,
        positionMs: Long,
        errorCause: String? = null,
    ) {
        val source = state.analyticsSource()
        tracker.track(
            EVENT_DECODER_ERROR,
            sourceParams(source) +
                analyticsParamsOf(
                    PARAM_ERROR_CODE to errorCode,
                    PARAM_ERROR_TYPE to errorType,
                    PARAM_ERROR_MESSAGE to message.analyticsMessage(),
                    PARAM_ERROR_CAUSE to errorCause,
                    PARAM_QUALITY to state.selectedQuality,
                    PARAM_POSITION to positionMs.formatPlaybackTimecode(),
                    PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                ),
        )
    }

    /**
     * Сбой инициализации аудиовыхода устройства (`ERROR_CODE_AUDIO_TRACK_INIT_FAILED` и др.).
     * Это проблема системного AudioFlinger / HDMI-выхода приставки, а не баг приложения: обычное
     * событие, а не non-fatal.
     */
    fun eventAudioOutputError(
        state: PlayerState.State,
        message: String,
        errorCode: String?,
        errorType: String?,
        positionMs: Long,
        errorCause: String? = null,
    ) {
        val source = state.analyticsSource()
        tracker.track(
            EVENT_AUDIO_OUTPUT_ERROR,
            sourceParams(source) +
                analyticsParamsOf(
                    PARAM_ERROR_CODE to errorCode,
                    PARAM_ERROR_TYPE to errorType,
                    PARAM_ERROR_MESSAGE to message.analyticsMessage(),
                    PARAM_ERROR_CAUSE to errorCause,
                    PARAM_QUALITY to state.selectedQuality,
                    PARAM_POSITION to positionMs.formatPlaybackTimecode(),
                    PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                ),
        )
    }

    /**
     * Восстановление Alloha исчерпало попытки на живой сессии (обычно CDN 403).
     * Первый отчёт по источнику идёт в non-fatal `player_error` (с `X-VD` и диагностикой сессии);
     * повторные нажатия «Повторить» на той же серии до следующего успешного старта — в обычное
     * событие `player_recovery_gave_up`, чтобы не плодить дубликаты в error-логах.
     */
    fun eventAllohaRecoveryExhausted(
        state: PlayerState.State,
        message: String,
        errorType: String,
        positionMs: Long,
        retryAttempts: Int,
        errorCause: String? = null,
    ) {
        val source = state.analyticsSource()
        if (source == lastReportedAllohaExhaustedSource) {
            eventRecoveryGaveUp(
                state = state,
                message = message,
                errorType = errorType,
                positionMs = positionMs,
                retryAttempts = retryAttempts,
                errorCause = errorCause,
            )
            return
        }
        lastReportedAllohaExhaustedSource = source
        eventPlaybackError(
            state = state,
            message = message,
            errorCode = null,
            errorType = errorType,
            positionMs = positionMs,
            retryAttempts = retryAttempts,
            errorCause = errorCause,
        )
    }

    /**
     * Восстановление Alloha исчерпало попытки, потому что свежая сессия не открывалась (resolve_failed).
     * Сам сбой резолва уже учтён `player_stream_resolve_failed` (там же решено, ошибка это или состояние
     * контента), поэтому здесь обычное событие, а не второй non-fatal на то же самое.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, error_type,
     * error_message, error_cause, retry_attempts, quality, position, position_ms.
     */
    fun eventRecoveryGaveUp(
        state: PlayerState.State,
        message: String,
        errorType: String?,
        positionMs: Long,
        retryAttempts: Int,
        errorCause: String? = null,
    ) {
        val source = state.analyticsSource()
        tracker.track(
            EVENT_RECOVERY_GAVE_UP,
            sourceParams(source) +
                analyticsParamsOf(
                    PARAM_ERROR_TYPE to errorType,
                    PARAM_ERROR_MESSAGE to message.analyticsMessage(),
                    PARAM_ERROR_CAUSE to errorCause,
                    PARAM_RETRY_ATTEMPTS to retryAttempts,
                    PARAM_QUALITY to state.selectedQuality,
                    PARAM_POSITION to positionMs.formatPlaybackTimecode(),
                    PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                ),
        )
    }

    /**
     * Ошибка источника пришла на самом конце потока (битый или обрезанный последний сегмент) и принята
     * за конец серии: пользователь её досмотрел, ретраи и экран ошибки ему не нужны.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, error_code,
     * error_message, error_cause, stream_host, quality, position, position_ms, duration_ms.
     */
    fun eventEndOfStreamError(
        state: PlayerState.State,
        errorCode: String?,
        message: String,
        errorCause: String?,
        positionMs: Long,
        durationMs: Long,
    ) {
        val source = state.analyticsSource()
        tracker.track(
            EVENT_END_OF_STREAM_ERROR,
            sourceParams(source) +
                analyticsParamsOf(
                    PARAM_ERROR_CODE to errorCode,
                    PARAM_ERROR_MESSAGE to message.analyticsMessage(),
                    PARAM_ERROR_CAUSE to errorCause,
                    PARAM_STREAM_HOST to state.streamUrl?.streamHost(),
                    PARAM_QUALITY to state.selectedQuality,
                    PARAM_POSITION to positionMs.formatPlaybackTimecode(),
                    PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
                    PARAM_DURATION_MS to durationMs.coerceAtLeast(0L),
                ),
        )
    }

    /**
     * Пользователь сменил качество с экрана ошибки декодера.
     *
     * Параметры: anime_id, anime_name, quality (выбранное), from_quality.
     */
    fun eventDecoderQualityChanged(
        animeId: Int,
        fromQuality: String?,
        quality: String,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_DECODER_QUALITY_CHANGED,
            playerParams(animeId, animeName) + analyticsParamsOf(
                PARAM_QUALITY to quality,
                PARAM_FROM_QUALITY to fromQuality,
            ),
        )
    }

    /**
     * Плеер сам перешёл на качество ниже после ошибки воспроизведения (выбор не пользователя).
     *
     * Параметры: anime_id, anime_name, quality (новое), from_quality.
     */
    fun eventQualityAutoFallback(
        animeId: Int,
        fromQuality: String?,
        quality: String,
        animeName: String? = null,
    ) {
        tracker.track(
            EVENT_QUALITY_AUTO_FALLBACK,
            playerParams(animeId, animeName) + analyticsParamsOf(
                PARAM_QUALITY to quality,
                PARAM_FROM_QUALITY to fromQuality,
            ),
        )
    }

    /**
     * Плееру не удалось получить playable stream URL из выбранного источника.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, reason,
     * error_type, error_message, retry_attempts, position, position_ms.
     */
    fun eventStreamResolveFailed(
        state: PlayerState.State,
        reason: String,
        positionMs: Long,
        retryAttempts: Int = 0,
        throwable: Throwable? = null,
        message: String? = null,
    ) {
        val source = state.analyticsSource()
        val errorType = throwable?.analyticsType()
        val errorMessage = (message ?: throwable?.analyticsMessage())?.analyticsMessage()
        val extras = analyticsParamsOf(
            PARAM_REASON to reason,
            PARAM_ERROR_TYPE to errorType,
            PARAM_ERROR_MESSAGE to errorMessage,
            PARAM_RETRY_ATTEMPTS to retryAttempts,
            PARAM_POSITION to positionMs.formatPlaybackTimecode(),
            PARAM_POSITION_MS to positionMs.coerceAtLeast(0L),
        )
        // Серия/озвучка недоступна на источнике (kodik_blocked / unavailable) — это состояние
        // контента, а не сбой приложения. Шлём обычное аналитическое событие, а не non-fatal.
        // Сетевой сбой на стороне пользователя (нет соединения с хостом) — тоже не баг приложения.
        if (reason in UNAVAILABLE_REASONS || isNetworkResolveFailure(throwable, errorMessage)) {
            tracker.track(
                EVENT_STREAM_RESOLVE_FAILED,
                sourceParams(source) +
                    extras,
            )
            return
        }
        if (source == lastReportedStreamFailureSource) return
        lastReportedStreamFailureSource = source
        val groupId = source.balancer.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { "$EVENT_STREAM_RESOLVE_FAILED:$it" }
            ?: EVENT_STREAM_RESOLVE_FAILED
        tracker.reportError(
            groupIdentifier = groupId,
            message = playerErrorReportMessage(
                eventName = EVENT_STREAM_RESOLVE_FAILED,
                source = source,
                extras = extras,
            ),
            throwable = throwable ?: syntheticPlayerError(
                eventName = EVENT_STREAM_RESOLVE_FAILED,
                message = errorMessage ?: reason,
            ),
        )
    }

    /**
     * Плеер запустил поток из выбранного источника.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing.
     */
    fun eventStreamStarted(state: PlayerState.State) {
        lastReportedStreamFailureSource = null
        lastReportedAllohaExhaustedSource = null
        tracker.track(EVENT_STREAM_STARTED, sourceParams(state.analyticsSource()))
    }

    /**
     * Пользователь вручную пропустил opening/ending.
     *
     * Параметры: anime_id, anime_name, video_id, player_id, episode, player, dubbing, skip_type,
     * from_ms, to_ms.
     */
    fun eventSkipSegmentSelected(
        state: PlayerState.State,
        type: PlayerSkipType,
        fromMs: Long,
        toMs: Long,
    ) {
        tracker.track(
            EVENT_SKIP_SEGMENT_SELECTED,
            sourceParams(state.analyticsSource()) + analyticsParamsOf(
                PARAM_SKIP_TYPE to type.analyticsValue(),
                PARAM_FROM_MS to fromMs.coerceAtLeast(0L),
                PARAM_TO_MS to toMs.coerceAtLeast(0L),
            ),
        )
    }

    private fun playerParams(
        animeId: Int,
        animeName: String?,
    ): Map<String, String> = analyticsParamsOf(
        PARAM_ANIME_ID to animeId.takeIf { it > 0 },
        PARAM_ANIME_NAME to animeName.takeIf { animeId > 0 },
    )

    private fun PlayerState.State.analyticsSource(): PlayerAnalyticsSource = PlayerAnalyticsSource(
        animeId = animeId,
        animeName = animeTitle,
        videoId = activeVideoId(this),
        playerId = activePlayerId(this),
        episode = activeEpisode(this),
        balancer = activeBalancerName(this),
        dubbing = activeDubbingName(this),
    )

    private fun sourceParams(source: PlayerAnalyticsSource): Map<String, String> = analyticsParamsOf(
        PARAM_ANIME_ID to source.animeId.takeIf { it > 0 },
        PARAM_ANIME_NAME to source.animeName.takeIf { source.animeId > 0 },
        PARAM_VIDEO_ID to source.videoId.takeIf { it > 0 },
        PARAM_PLAYER_ID to source.playerId,
        PARAM_EPISODE to source.episode,
        PARAM_PLAYER to source.balancer,
        PARAM_DUBBING to source.dubbing,
    )

    private fun playerErrorReportMessage(
        eventName: String,
        source: PlayerAnalyticsSource,
        extras: Map<String, String>,
    ): String {
        val params = mapOf(
            PARAM_ANIME_ID to source.animeId.toString(),
        ) + analyticsParamsOf(
            PARAM_ANIME_NAME to source.animeName,
        ) + mapOf(
            PARAM_VIDEO_ID to source.videoId.toString(),
        ) + analyticsParamsOf(
            PARAM_PLAYER_ID to source.playerId,
            PARAM_EPISODE to source.episode,
            PARAM_PLAYER to source.balancer,
            PARAM_DUBBING to source.dubbing,
        ) + extras

        return buildString {
            append("PlayerViewModel: ")
            append(eventName)
            params.forEach { (key, value) ->
                append(", ")
                append(key)
                append("=")
                append(value)
            }
        }
    }

    private fun syntheticPlayerError(
        eventName: String,
        message: String,
    ): Throwable = IllegalStateException("$eventName: ${message.analyticsMessage() ?: "unknown"}")

    private fun PlayerState.State.hasNextEpisode(): Boolean {
        val selection = normalizedSourceSelection(this)
        return selection.episodeIndex < activeDubbingEpisodes(this).lastIndex
    }

    private fun Throwable.analyticsMessage(): String? = (message ?: message)
        ?.analyticsMessage()

    private fun String.analyticsMessage(): String? = trim()
        .takeIf { it.isNotBlank() }
        ?.lineSequence()
        ?.joinToString(" ")
        ?.take(MAX_ERROR_MESSAGE_LENGTH)

    private fun PlayerSkipType.analyticsValue(): String = when (this) {
        PlayerSkipType.Opening -> "opening"
        PlayerSkipType.Ending -> "ending"
    }

    private fun PlayerNextEpisodeSource.analyticsValue(): String = when (this) {
        PlayerNextEpisodeSource.Controls -> "controls"
        PlayerNextEpisodeSource.EndPrompt -> "end_prompt"
        PlayerNextEpisodeSource.EpisodeEnd -> "episode_end"
        PlayerNextEpisodeSource.UnavailableDialog -> "unavailable_dialog"
    }

    internal companion object {
        private const val DEBUG_LOG_TAG = PersistedLogTags.PLAYER_VIEW_MODEL
        private const val PARAM_ANIME_ID = "anime_id"
        private const val PARAM_ANIME_NAME = "anime_name"
        private const val PARAM_DUBBING = "dubbing"
        private const val PARAM_DURATION_MS = "duration_ms"
        private const val PARAM_EPISODE = "episode"
        private const val PARAM_ERROR_CODE = "error_code"
        private const val PARAM_ERROR_MESSAGE = "error_message"
        private const val PARAM_ERROR_TYPE = "error_type"
        private const val PARAM_FROM_MS = "from_ms"
        private const val PARAM_FROM_QUALITY = "from_quality"
        private const val PARAM_HAS_NEXT_EPISODE = "has_next_episode"
        private const val PARAM_INDEX = "index"
        private const val PARAM_LEVEL = "level"
        private const val PARAM_MODE = "mode"
        private const val PARAM_PLAYER = "player"
        private const val PARAM_PLAYER_ID = "player_id"
        private const val PARAM_POSITION = "position"
        private const val PARAM_POSITION_MS = "position_ms"
        private const val PARAM_QUALITY = "quality"
        private const val PARAM_REASON = "reason"
        private const val PARAM_RETRY_ATTEMPTS = "retry_attempts"
        private const val PARAM_ERROR_CAUSE = "error_cause"
        private const val PARAM_STREAM_HOST = "stream_host"
        private const val PARAM_SOURCE_REFRESHES = "source_refreshes"
        private const val PARAM_IFRAME_CHANGED = "iframe_changed"
        private const val PARAM_HOST_FAILOVERS = "host_failovers"
        private const val PARAM_SKIP_TYPE = "skip_type"
        private const val PARAM_SOURCE = "source"
        private const val PARAM_SPEED = "speed"
        private const val PARAM_TO_MS = "to_ms"
        private const val PARAM_VIDEO_ID = "video_id"
        private const val MAX_ERROR_MESSAGE_LENGTH = 180

        // Коды ошибок Media3, которые вызваны сетью/окружением, а не багом приложения —
        // не репортим их как non-fatal, чтобы не засорять крэш-репортинг.
        private val IGNORED_ERROR_CODES = setOf(
            // Нет соединения с сервером (обрыв сети, недоступный хост).
            "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
            // Сервер вернул некорректный HTTP-статус (4xx/5xx на отдаче потока).
            "ERROR_CODE_IO_BAD_HTTP_STATUS",
            // Таймаут операции плеера (медленная сеть или зависшая операция железа).
            "ERROR_CODE_TIMEOUT",
            // Систему забрала аппаратный кодек (фон, другое приложение): повтор пересоздаёт его сам,
            // а в error-лог такой отказ ничего не добавляет.
            "ERROR_CODE_DECODING_RESOURCES_RECLAIMED",
        )

        // Причины «серия недоступна на источнике»: контентное состояние, не баг приложения —
        // отправляем как обычную аналитику, а не как non-fatal ошибку.
        private val UNAVAILABLE_REASONS = setOf(
            PlayerStreamResult.REASON_KODIK_BLOCKED,
            PlayerStreamResult.REASON_UNAVAILABLE,
        )

        const val SECURITY_EXCEPTION_TYPE = "SecurityException"
        const val EVENT_BALANCER_SELECTED = "player_balancer_selected"
        const val EVENT_DETAILS_SELECTED = "player_details_selected"
        const val EVENT_DUBBING_SELECTED = "player_dubbing_selected"
        const val EVENT_NEXT_EPISODE_SELECTED = "player_next_episode_selected"
        const val EVENT_PREVIOUS_EPISODE_SELECTED = "player_previous_episode_selected"
        const val EVENT_QUALITY_SELECTED = "player_quality_selected"
        const val EVENT_RATE_TITLE_SELECTED = "player_rate_title_selected"
        const val EVENT_MANAGE_SUBSCRIPTIONS_SELECTED = "player_manage_subscriptions_selected"
        const val EVENT_RESIZE_MODE_SELECTED = "player_resize_mode_selected"
        const val EVENT_RETRY_STREAM_SELECTED = "player_retry_stream_selected"
        const val EVENT_SCREEN_OPENED = "player_screen"
        const val EVENT_EPISODE_COMPLETED = "player_episode_completed"
        const val EVENT_EPISODE_FULLY_COMPLETED = "player_episode_fully_completed"
        const val EVENT_PLAYER_ERROR = "player_error"
        const val EVENT_DECODER_ERROR = "player_decoder_error"
        const val EVENT_AUDIO_OUTPUT_ERROR = "player_audio_output_error"
        const val EVENT_RECOVERY_GAVE_UP = "player_recovery_gave_up"
        const val EVENT_END_OF_STREAM_ERROR = "player_end_of_stream_error"
        const val EVENT_DECODER_QUALITY_CHANGED = "player_decoder_quality_changed"
        const val EVENT_QUALITY_AUTO_FALLBACK = "player_quality_auto_fallback"
        const val EVENT_SKIP_SEGMENT_SELECTED = "player_skip_segment_selected"
        const val EVENT_SPEED_SELECTED = "player_speed_selected"
        const val EVENT_STREAM_STARTED = "player_stream_started"
        const val EVENT_STREAM_RESOLVE_FAILED = "player_stream_resolve_failed"
        const val EVENT_ZOOM_LEVEL_SELECTED = "player_zoom_level_selected"
    }
}
