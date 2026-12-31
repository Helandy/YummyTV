package su.afk.yummy.tv.feature.player.handler

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.ResolveDetail
import su.afk.yummy.tv.domain.player.usecase.GetPlayerSourceGraphUseCase
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerSourceGraph
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.mapper.toPresentationSourceGraph
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.activeVideoId
import su.afk.yummy.tv.feature.player.utils.selectionForVideo
import su.afk.yummy.tv.feature.player.utils.toSourceRequest

/** Описывает, как обращаться с позицией просмотра при запросе нового потока. */
internal enum class PlayerStreamResumeMode {
    /** Сохраняет текущую позицию, если выбранный источник фактически остается тем же. */
    PreserveCurrent,

    /** Сбрасывает текущую позицию, потому что пользователь явно выбрал другую серию. */
    SelectedSourceOnly,
}

/** Координирует обновление графа источников и получение потока, не владея UI-состоянием. */
internal class PlayerSourceStreamHandler(
    private val streamHandler: PlayerStreamHandler,
    private val getPlayerSourceGraph: GetPlayerSourceGraphUseCase,
    private val analytics: PlayerAnalytics,
) {
    /**
     * Загружает граф источников для текущего состояния плеера.
     *
     * Возвращает инструкцию вместо мутации состояния, чтобы ViewModel сохраняла контроль над jobs,
     * проверкой destination и применением UI-состояния.
     */
    suspend fun loadSourceGraph(
        state: PlayerState.State,
        forceRefreshVideos: Boolean = false,
        loadStreamOnFailure: Boolean = false,
        loadStreamAfterRefresh: Boolean = false,
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        refreshStreamOnFailure: Boolean = !forceRefreshVideos,
    ): PlayerSourceGraphLoadResult {
        val request = state.toSourceRequest()
        if (request.animeId <= 0) {
            return if (loadStreamOnFailure || loadStreamAfterRefresh) {
                PlayerSourceGraphLoadResult.LoadStream(
                    resumeMode = resumeMode,
                    refreshSourcesOnFailure = refreshStreamOnFailure,
                )
            } else {
                PlayerSourceGraphLoadResult.Ignore
            }
        }

        // Сборка графа (группировки по балансерам × озвучкам × сериям) и маппинг — CPU
        val sourceGraph = runSuspendCatching {
            withContext(Dispatchers.Default) {
                getPlayerSourceGraph(
                    request = request,
                    forceRefreshVideos = forceRefreshVideos,
                ).toPresentationSourceGraph()
            }
        }.getOrElse {
            return if (loadStreamOnFailure) {
                PlayerSourceGraphLoadResult.LoadStream(
                    resumeMode = resumeMode,
                    refreshSourcesOnFailure = refreshStreamOnFailure,
                )
            } else {
                PlayerSourceGraphLoadResult.Ignore
            }
        }

        if (sourceGraph.balancers.isEmpty()) {
            return if (loadStreamOnFailure) {
                PlayerSourceGraphLoadResult.LoadStream(
                    resumeMode = resumeMode,
                    refreshSourcesOnFailure = refreshStreamOnFailure,
                )
            } else {
                PlayerSourceGraphLoadResult.Ignore
            }
        }

        return PlayerSourceGraphLoadResult.SourceGraph(
            sourceGraph = sourceGraph,
            loadStreamAfterRefresh = loadStreamAfterRefresh,
            resumeMode = resumeMode,
            refreshStreamOnFailure = refreshStreamOnFailure,
        )
    }

    /**
     * Применяет загруженный граф источников.
     *
     * Выбор привязывается к текущему активному видео: граф мог прийти после того, как
     * пользователь сменил озвучку, и его selection (посчитанный на момент запроса) откатил бы выбор.
     * Если после обновления меняется активный iframe, сбрасывает UI-поля текущего потока.
     */
    fun applySourceGraph(
        state: PlayerState.State,
        sourceGraph: PlayerSourceGraph,
    ): PlayerState.State {
        val previousIframeUrl = activeIframeUrl(state)
        val nextState = state.copy(
            sourceGraph = sourceGraph,
            sourceSelection = sourceGraph.selectionForVideo(activeVideoId(state))
                ?: sourceGraph.selection,
        )
        return if (activeIframeUrl(nextState) != previousIframeUrl) {
            preparingStreamLoad(nextState, PlayerStreamResumeMode.PreserveCurrent)
        } else {
            nextState
        }
    }

    /**
     * Очищает текущий resolved stream перед загрузкой другого источника.
     *
     * В зависимости от [resumeMode] позиция просмотра сохраняется для перезагрузки того же
     * источника или сбрасывается при явном переключении серии.
     */
    fun preparingStreamLoad(
        state: PlayerState.State,
        resumeMode: PlayerStreamResumeMode,
    ): PlayerState.State {
        val preservePlaybackPosition = resumeMode == PlayerStreamResumeMode.PreserveCurrent
        return state.copy(
            streamUrl = null,
            streamHeaders = emptyMap(),
            servers = null,
            streamQualityMap = null,
            streamFailoverHost = null,
            streamSourceLabel = null,
            playerError = null,
            kodikBlockedError = null,
            resolveStatus = PlayerStreamResolveStatus.Preparing,
            resolveLog = persistentListOf(),
            dubbingResumeMs = if (preservePlaybackPosition) state.dubbingResumeMs else -1L,
            resumeFromMs = if (preservePlaybackPosition) state.resumeFromMs else 0L,
            playbackPositionMs = if (preservePlaybackPosition) state.playbackPositionMs else 0L,
            playbackDurationMs = if (preservePlaybackPosition) state.playbackDurationMs else 0L,
            isPlaybackRecovering = false,
            // Alloha's dubbing/subtitle lists belong to the source that produced them. The UI
            // decides whether to offer the Alloha tab purely from these being non-empty, so
            // leaving them behind shows that tab for a Kodik (or any other) source.
            allohaAudioTracks = emptyList(),
            selectedAllohaAudioId = null,
            allohaSubtitles = emptyList(),
            selectedAllohaSubtitleIndex = null,
        )
    }

    /** Подготавливает состояние перед resolve активного iframe URL. */
    fun preparingStreamResolve(
        state: PlayerState.State,
        preserveCurrentStream: Boolean = false,
    ): PlayerState.State = if (preserveCurrentStream) {
        state.copy(
            playerError = null,
            kodikBlockedError = null,
        )
    } else {
        state.copy(
            streamUrl = null,
            streamHeaders = emptyMap(),
            servers = null,
            streamQualityMap = null,
            streamFailoverHost = null,
            streamSourceLabel = null,
            playerError = null,
            kodikBlockedError = null,
            resolveStatus = PlayerStreamResolveStatus.Preparing,
            resolveLog = persistentListOf(),
            resumeFromMs = 0L,
            playbackPositionMs = 0L,
            playbackDurationMs = 0L,
            // Same reason as in preparingStreamLoad - only the preserve branch above keeps them,
            // because that one is the in-place recovery of the very same Alloha stream.
            allohaAudioTracks = emptyList(),
            selectedAllohaAudioId = null,
            allohaSubtitles = emptyList(),
            selectedAllohaSubtitleIndex = null,
        )
    }

    /**
     * Превращает активный iframe в playable stream.
     *
     * При первой ошибке resolve может попросить ViewModel обновить `/videos` и повторить один раз.
     * Когда [refreshSourcesOnFailure] равен false, возвращаемое состояние содержит финальную
     * ошибку для UI.
     */
    suspend fun resolveStream(
        state: PlayerState.State,
        pendingResume: Long?,
        destinationResumeMs: Long?,
        resumeMode: PlayerStreamResumeMode,
        refreshSourcesOnFailure: Boolean,
        selectedQualityOverride: String? = null,
        forceRefresh: Boolean = false,
        retryAttempts: Int = 0,
        onStatus: (PlayerStreamResolveStatus) -> Unit = {},
        onDetail: (ResolveDetail) -> Unit = {},
        positionMs: () -> Long = { 0L },
        durationMs: () -> Long = { 0L },
    ): PlayerStreamLoadResult {
        var lastStatus: PlayerStreamResolveStatus? = null
        val details = mutableListOf<ResolveDetail>()
        val resolveContext = StreamResolveContext(
            pendingResume = pendingResume,
            destinationResumeMs = destinationResumeMs,
            resumeMode = resumeMode,
            refreshSourcesOnFailure = refreshSourcesOnFailure,
            retryAttempts = retryAttempts,
        )
        val result = runSuspendCatching {
            streamHandler.resolve(
                state = state,
                pendingResumeMs = pendingResume,
                selectedQualityOverride = selectedQualityOverride,
                forceRefresh = forceRefresh,
                onStatus = { status ->
                    lastStatus = status
                    onStatus(status)
                },
                onDetail = { detail ->
                    details += detail
                    onDetail(detail)
                },
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }.getOrElse { exception ->
            return handleStreamResolveException(state, exception, resolveContext, lastStatus, details)
        }

        return handleStreamResolveResult(state, result, resolveContext, lastStatus, details)
    }

    private data class StreamResolveContext(
        val pendingResume: Long?,
        val destinationResumeMs: Long?,
        val resumeMode: PlayerStreamResumeMode,
        val refreshSourcesOnFailure: Boolean,
        val retryAttempts: Int,
    )

    private fun handleStreamResolveException(
        state: PlayerState.State,
        exception: Throwable,
        context: StreamResolveContext,
        lastStatus: PlayerStreamResolveStatus?,
        details: List<ResolveDetail>,
    ): PlayerStreamLoadResult {
        if (context.refreshSourcesOnFailure) {
            return PlayerStreamLoadResult.RefreshSources(context.resumeMode)
        }
        analytics.eventStreamResolveFailed(
            state = state,
            reason = PlayerStreamResult.REASON_EXCEPTION,
            positionMs = context.pendingResume ?: 0L,
            retryAttempts = context.retryAttempts,
            throwable = exception,
        )
        return PlayerStreamLoadResult.State(
            state.copy(
                streamUrl = null,
                streamHeaders = emptyMap(),
                servers = null,
                streamQualityMap = null,
                playerError = streamHandler.withFailedStep(
                    streamHandler.playbackErrorMessage(
                        exception.message ?: exception.message.orEmpty(),
                    ),
                    lastStatus,
                    details.toList(),
                    replaceGenericMessage = true,
                ),
            ),
            consumedDestinationResume = false,
        )
    }

    private fun handleStreamResolveResult(
        state: PlayerState.State,
        result: PlayerStreamResult,
        context: StreamResolveContext,
        lastStatus: PlayerStreamResolveStatus?,
        details: List<ResolveDetail>,
    ): PlayerStreamLoadResult = when (result) {
        is PlayerStreamResult.Stream -> {
            analytics.eventStreamStarted(state)
            PlayerStreamLoadResult.State(
                state.copy(
                    streamHeaders = result.headers,
                    servers = result.servers,
                    streamQualityMap = result.qualities,
                    selectedQuality = result.selectedQuality,
                    allohaAudioTracks = result.allohaAudioTracks,
                    selectedAllohaAudioId = result.selectedAllohaAudioId,
                    allohaSubtitles = result.allohaSubtitles,
                    selectedAllohaSubtitleIndex = result.defaultSubtitleIndex,
                    streamUrl = result.url,
                    streamFailoverHost = result.failoverHost,
                    streamSourceLabel = result.sourceLabel,
                    resumeFromMs = result.resumeFromMs,
                    dubbingResumeMs = if (result.consumedPendingResume) {
                        -1L
                    } else {
                        state.dubbingResumeMs
                    },
                ),
                consumedDestinationResume =
                context.destinationResumeMs != null && context.pendingResume == context.destinationResumeMs,
            )
        }

        is PlayerStreamResult.KodikBlocked -> {
            if (context.refreshSourcesOnFailure) {
                PlayerStreamLoadResult.RefreshSources(context.resumeMode)
            } else {
                analytics.eventStreamResolveFailed(
                    state = state,
                    reason = PlayerStreamResult.REASON_KODIK_BLOCKED,
                    positionMs = context.pendingResume ?: 0L,
                    retryAttempts = context.retryAttempts,
                    message = result.message,
                )
                PlayerStreamLoadResult.State(
                    state.copy(kodikBlockedError = result.message),
                    consumedDestinationResume = false,
                )
            }
        }

        is PlayerStreamResult.PlayerError -> {
            if (context.refreshSourcesOnFailure) {
                PlayerStreamLoadResult.RefreshSources(context.resumeMode)
            } else {
                analytics.eventStreamResolveFailed(
                    state = state,
                    reason = result.reason,
                    positionMs = context.pendingResume ?: 0L,
                    retryAttempts = context.retryAttempts,
                    message = result.detail ?: result.message,
                )
                PlayerStreamLoadResult.State(
                    state.copy(
                        playerError = streamHandler.withFailedStep(
                            result.message,
                            lastStatus,
                            details.toList(),
                            replaceGenericMessage = result.reason == PlayerStreamResult.REASON_FAILED,
                            technicalReason = result.detail,
                        ),
                    ),
                    consumedDestinationResume = false,
                )
            }
        }
    }

    /** Форматирует ошибки ExoPlayer, не запуская логику обновления источников. */
    fun playbackErrorMessage(
        message: String,
        errorCode: String? = null,
    ): String = streamHandler.playbackErrorMessage(message, errorCode)

    suspend fun rememberServer(server: String) = streamHandler.rememberServer(server)

    /** Забывает закэшированный поток источника: его ссылки ведут на отказавший узел CDN. */
    fun invalidateStreamCache(iframeUrl: String) = streamHandler.invalidateCache(iframeUrl)

    /** Закрывает живые сессии источников при уходе из плеера, чтобы они не работали в фоне. */
    fun releaseStreamSessions() = streamHandler.releaseSessions()

    /** Источник модуля забывает выбор пользователя для видео; `true` — поток нужно перезагрузить. */
    fun forgetSourceSelection(iframeUrl: String): Boolean = streamHandler.forgetSourceSelection(iframeUrl)
}

/** Инструкция после попытки загрузить или обновить граф источников плеера. */
internal sealed interface PlayerSourceGraphLoadResult {
    /** Граф источников загружен и должен быть применен к текущему состоянию экрана. */
    data class SourceGraph(
        val sourceGraph: PlayerSourceGraph,
        val loadStreamAfterRefresh: Boolean,
        val resumeMode: PlayerStreamResumeMode,
        val refreshStreamOnFailure: Boolean,
    ) : PlayerSourceGraphLoadResult

    /** Граф не удалось или не нужно применять, но получение потока можно продолжить. */
    data class LoadStream(
        val resumeMode: PlayerStreamResumeMode,
        val refreshSourcesOnFailure: Boolean,
    ) : PlayerSourceGraphLoadResult

    /** Ничего менять и загружать не нужно. */
    data object Ignore : PlayerSourceGraphLoadResult
}

/** Инструкция после попытки получить playable stream. */
internal sealed interface PlayerStreamLoadResult {
    /** Поток получен, а поля состояния готовы к merge в состояние экрана. */
    data class State(
        val state: PlayerState.State,
        val consumedDestinationResume: Boolean,
    ) : PlayerStreamLoadResult

    /** Получение потока один раз упало, вызывающая сторона должна обновить источники и повторить. */
    data class RefreshSources(val resumeMode: PlayerStreamResumeMode) : PlayerStreamLoadResult
}
