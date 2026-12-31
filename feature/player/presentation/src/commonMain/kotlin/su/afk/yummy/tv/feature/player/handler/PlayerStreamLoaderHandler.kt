package su.afk.yummy.tv.feature.player.handler

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.behavior.AllohaSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.DefaultSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.PlayerSourceBehavior
import su.afk.yummy.tv.feature.player.host.PlayerChangePlayerHint
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.withResolveDetail
import su.afk.yummy.tv.feature.player.utils.withResolveStep

/**
 * Управляет асинхронной загрузкой графа источников, резолвом потока и применением результата к State.
 */
internal class PlayerStreamLoaderHandler(
    private val scope: CoroutineScope,
    private val sourceStreamHandler: PlayerSourceStreamHandler,
    private val displaySettings: PlayerDisplaySettingsHandler,
    private val allohaSource: AllohaSourceBehavior,
    private val defaultSource: DefaultSourceBehavior,
    private val sourceBehaviors: List<PlayerSourceBehavior>,
    private val changePlayerHint: PlayerChangePlayerHint,
    private val host: PlayerSourceHost,
    private val currentState: () -> PlayerState.State,
    private val liveState: () -> PlayerState.State,
    private val updateState: (PlayerState.State.() -> PlayerState.State) -> Unit,
    private val getPendingDestinationResumeMs: () -> Long?,
    private val clearPendingDestinationResumeMs: () -> Unit,
    private val syncBackStackDestination: () -> Unit,
) {
    private var sourceGraphJob: Job? = null
    private var extractionJob: Job? = null

    fun cancelAll() {
        sourceGraphJob?.cancel()
        extractionJob?.cancel()
    }

    fun cancelStreamLoad() {
        extractionJob?.cancel()
    }

    /** Перезагружает поток на качестве [quality] с позиции [positionMs] (после ошибки воспроизведения). */
    fun reloadWithQuality(
        quality: String,
        positionMs: Long,
    ) {
        val position = positionMs.coerceAtLeast(0L)
        allohaSource.onQualitySelected(quality)
        defaultSource.reset()
        updateState {
            copy(
                selectedQuality = quality,
                resumeFromMs = position,
                playbackPositionMs = position,
                manualQualityEpisode = activeEpisode(currentState()),
                retryKey = retryKey + 1,
            )
        }
        loadStream(
            refreshSourcesOnFailure = true,
            selectedQualityOverride = quality,
            forceRefresh = true,
        )
    }

    /** Обновляет граф источников (с учётом TTL кэша) и один раз запускает получение потока. */
    fun refreshSourceGraphThenLoadStream(
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        forceRefresh: Boolean = false,
        selectedQualityOverride: String? = null,
    ) {
        loadSourceGraph(
            forceRefreshVideos = false,
            loadStreamOnFailure = true,
            loadStreamAfterRefresh = true,
            resumeMode = resumeMode,
            refreshStreamOnFailure = false,
            streamForceRefresh = forceRefresh,
            streamQualityOverride = selectedQualityOverride,
        )
    }

    /**
     * Запускает загрузку графа источников и применяет результат handler-а к состоянию экрана.
     *
     * Устаревший результат от прошлой серии не применится: [cancelAll] отменяет [sourceGraphJob].
     */
    fun loadSourceGraph(
        forceRefreshVideos: Boolean = false,
        loadStreamOnFailure: Boolean = false,
        loadStreamAfterRefresh: Boolean = false,
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        refreshStreamOnFailure: Boolean = !forceRefreshVideos,
        streamForceRefresh: Boolean = false,
        streamQualityOverride: String? = null,
    ) {
        sourceGraphJob?.cancel()
        sourceGraphJob = scope.launch {
            when (
                val result = sourceStreamHandler.loadSourceGraph(
                    state = currentState(),
                    forceRefreshVideos = forceRefreshVideos,
                    loadStreamOnFailure = loadStreamOnFailure,
                    loadStreamAfterRefresh = loadStreamAfterRefresh,
                    resumeMode = resumeMode,
                    refreshStreamOnFailure = refreshStreamOnFailure,
                )
            ) {
                PlayerSourceGraphLoadResult.Ignore -> Unit

                is PlayerSourceGraphLoadResult.LoadStream -> {
                    loadStream(
                        resumeMode = result.resumeMode,
                        refreshSourcesOnFailure = result.refreshSourcesOnFailure,
                        selectedQualityOverride = streamQualityOverride,
                        forceRefresh = streamForceRefresh,
                    )
                }

                is PlayerSourceGraphLoadResult.SourceGraph -> {
                    val previousIframeUrl = activeIframeUrl(currentState())
                    updateState {
                        sourceStreamHandler.applySourceGraph(
                            state = this,
                            sourceGraph = result.sourceGraph,
                        )
                    }
                    displaySettings.observeActive(host)
                    if (
                        result.loadStreamAfterRefresh ||
                        activeIframeUrl(currentState()) != previousIframeUrl
                    ) {
                        loadStream(
                            resumeMode = result.resumeMode,
                            refreshSourcesOnFailure = result.refreshStreamOnFailure,
                            selectedQualityOverride = streamQualityOverride,
                            forceRefresh = streamForceRefresh,
                        )
                    }
                }
            }
        }
    }

    /**
     * Запускает получение потока для активного источника.
     *
     * Первая ошибка resolve может запросить принудительное обновление источников; повтор отключает
     * этот флаг, чтобы последующие ошибки показались пользователю без бесконечного цикла.
     */
    fun loadStream(
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        refreshSourcesOnFailure: Boolean = true,
        selectedQualityOverride: String? = null,
        forceRefresh: Boolean = false,
    ) {
        if (resumeMode == PlayerStreamResumeMode.SelectedSourceOnly) {
            clearPendingDestinationResumeMs()
        }
        extractionJob?.cancel()
        extractionJob = scope.launch {
            val preserveStreamDuringRecovery = sourceBehaviors.any { it.keepsStreamWhileResolving() }
            val state = currentState()
            val wasAlreadyResolving = state.streamUrl == null &&
                state.playerError == null &&
                state.kodikBlockedError == null
            val hintTimerAlreadyRunning = wasAlreadyResolving && changePlayerHint.isRunning
            if (!hintTimerAlreadyRunning && !preserveStreamDuringRecovery) {
                startChangePlayerHintTimer()
            }
            val canPreserveCurrent = resumeMode == PlayerStreamResumeMode.PreserveCurrent
            val currentLive = liveState()
            val stateResumeMs = sourceBehaviors
                .firstNotNullOfOrNull { it.recoveryResumePositionMs() }
                ?.takeIf { canPreserveCurrent }
                ?: currentLive.playbackPositionMs.takeIf { canPreserveCurrent && it > 0L }
                ?: currentLive.resumeFromMs.takeIf { canPreserveCurrent && it > 0L }
            val destinationResumeMs = getPendingDestinationResumeMs().takeIf { canPreserveCurrent }
            updateState {
                sourceStreamHandler.preparingStreamResolve(
                    state = this,
                    preserveCurrentStream = preserveStreamDuringRecovery,
                )
            }
            val resolveStartedAtMs = currentEpochMillis()
            val s = currentState()
            // Переход на другой источник: сокет и отчёты Alloha больше не нужны. Новая Alloha-сессия
            // сама заменяет прошлую, поэтому закрываем только при уходе с Alloha.
            if (!allohaSource.handles(s)) sourceStreamHandler.releaseStreamSessions()
            val pendingResume = s.dubbingResumeMs.takeIf { canPreserveCurrent && it > 0L }
                ?: destinationResumeMs
                ?: stateResumeMs
            when (
                val result = sourceStreamHandler.resolveStream(
                    state = s,
                    pendingResume = pendingResume,
                    destinationResumeMs = destinationResumeMs,
                    resumeMode = resumeMode,
                    refreshSourcesOnFailure = refreshSourcesOnFailure,
                    selectedQualityOverride = selectedQualityOverride,
                    forceRefresh = forceRefresh,
                    retryAttempts = sourceBehaviors.maxOfOrNull { it.retryAttempts } ?: 0,
                    positionMs = { liveState().playbackPositionMs },
                    durationMs = { liveState().playbackDurationMs },
                    onStatus = { status ->
                        updateState { withResolveStep(status, currentEpochMillis() - resolveStartedAtMs) }
                    },
                    onDetail = { detail ->
                        updateState { withResolveDetail(detail, currentEpochMillis() - resolveStartedAtMs) }
                    },
                )
            ) {
                is PlayerStreamLoadResult.RefreshSources -> {
                    refreshSourceGraphThenLoadStream(result.resumeMode)
                }

                is PlayerStreamLoadResult.State -> applyResolvedStream(result)
            }
        }
    }

    private suspend fun applyResolvedStream(result: PlayerStreamLoadResult.State) {
        val resolveFailed = result.state.playerError != null ||
            result.state.kodikBlockedError != null
        if (resolveFailed && sourceBehaviors.any { it.retriesFailedResolve() }) return
        // Все поведения должны закрыть своё восстановление, поэтому не any { }.
        val completedRecovery = sourceBehaviors.fold(false) { completed, behavior ->
            behavior.onStreamResolved(result, resolveFailed) || completed
        }
        if (result.consumedDestinationResume) {
            clearPendingDestinationResumeMs()
        }
        changePlayerHint.cancel()
        updateState {
            copy(
                streamUrl = result.state.streamUrl,
                streamHeaders = result.state.streamHeaders,
                servers = result.state.servers,
                streamQualityMap = result.state.streamQualityMap,
                selectedQuality = result.state.selectedQuality,
                streamFailoverHost = result.state.streamFailoverHost,
                streamSourceLabel = result.state.streamSourceLabel,
                allohaAudioTracks = result.state.allohaAudioTracks,
                selectedAllohaAudioId = result.state.selectedAllohaAudioId,
                allohaSubtitles = result.state.allohaSubtitles,
                selectedAllohaSubtitleIndex = result.state.selectedAllohaSubtitleIndex,
                playerError = result.state.playerError,
                kodikBlockedError = result.state.kodikBlockedError,
                resumeFromMs = result.state.resumeFromMs,
                dubbingResumeMs = result.state.dubbingResumeMs,
                retryKey = if (completedRecovery && !resolveFailed) {
                    retryKey + 1
                } else {
                    retryKey
                },
                isPlaybackRecovering = completedRecovery && !resolveFailed,
                showChangePlayerHint = false,
                resolveStatus = null,
                resolveLog = persistentListOf(),
            )
        }
        if (resolveFailed) return
        if (completedRecovery) {
            // Тихий повтор уже получил новую ссылку, но плеер может снова зависнуть на загрузке
            // (узел не отвечает): сторож срабатывает один раз на заход в буферизацию и больше не
            // придёт, а таймер подсказки выше сброшен. Без этого юзер остаётся с голым спиннером.
            changePlayerHint.start(CHANGE_PLAYER_HINT_DELAY_MS) { currentState().isPlaybackRecovering }
        }
        syncBackStackDestination()
        sourceBehaviors.forEach { it.afterStreamApplied(result) }
    }

    /** Показывает подсказку "сменить плеер" в UI, если поток не резолвится дольше [CHANGE_PLAYER_HINT_DELAY_MS]. */
    private fun startChangePlayerHintTimer() {
        changePlayerHint.cancel()
        updateState { copy(showChangePlayerHint = false) }
        changePlayerHint.start(CHANGE_PLAYER_HINT_DELAY_MS)
    }

    private companion object {
        const val CHANGE_PLAYER_HINT_DELAY_MS = 10_000L
    }
}
