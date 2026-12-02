package su.afk.yummy.tv.feature.player.handler

import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerCompletionAnalyticsKey
import su.afk.yummy.tv.feature.player.model.PlayerProgressSnapshot
import su.afk.yummy.tv.feature.player.utils.completionAnalyticsKey
import su.afk.yummy.tv.feature.player.utils.isFirstEpisodeNumber
import su.afk.yummy.tv.feature.player.utils.progressContext
import su.afk.yummy.tv.feature.player.utils.progressSnapshot
import su.afk.yummy.tv.feature.player.utils.remoteVideoId
import javax.inject.Inject

/**
 * Координирует сохранение прогресса просмотра и аналитику завершения эпизода.
 *
 * Handler не владеет корутинами: он готовит запросы на сохранение и выполняет suspend-операции,
 * а ViewModel решает, когда запускать их в своем scope.
 */
internal class PlayerPlaybackProgressHandler @Inject constructor(
    private val progressHandler: PlayerProgressHandler,
    private val analytics: PlayerAnalytics,
) {
    private val completedAnalyticsSources = mutableSetOf<PlayerCompletionAnalyticsKey>()
    private val fullyCompletedAnalyticsSources = mutableSetOf<PlayerCompletionAnalyticsKey>()

    /** Создает запрос на обычное сохранение прогресса из события плеера. */
    fun progressSaveRequest(
        state: PlayerState.State,
        snapshot: PlayerProgressSnapshot,
        forceRemoteSync: Boolean = false,
        leaving: Boolean = false,
    ): PlayerProgressSaveRequest =
        PlayerProgressSaveRequest(
            context = state.progressContext(),
            snapshot = snapshot,
            remoteVideoId = state.remoteVideoId(),
            forceRemoteSync = forceRemoteSync,
            leaving = leaving,
        )

    /**
     * Создает запрос на сохранение текущего прогресса перед уходом с экрана.
     *
     * Возвращает `null`, если активный источник неполный и сохранять нечего.
     */
    fun currentProgressSaveRequest(
        state: PlayerState.State,
    ): PlayerProgressSaveRequest? =
        state.progressSnapshot(
            positionMs = state.playbackPositionMs.takeIf { it > 0L }
                ?: state.resumeFromMs.coerceAtLeast(0L),
            durationMs = state.playbackDurationMs,
        )?.let { snapshot ->
            PlayerProgressSaveRequest(
                context = state.progressContext(),
                snapshot = snapshot,
                remoteVideoId = state.remoteVideoId(),
                forceRemoteSync = true,
                leaving = true,
            )
        }

    /**
     * Создает запрос на continue target для следующей серии.
     *
     * Для первой серии запрос не создается, чтобы не перетирать нормальную точку продолжения
     * стартовым эпизодом.
     */
    fun continueTargetRequest(state: PlayerState.State): PlayerContinueTargetRequest? {
        val snapshot = state.progressSnapshot(positionMs = 0L, durationMs = 0L) ?: return null
        if (snapshot.episode.isFirstEpisodeNumber()) return null
        return PlayerContinueTargetRequest(
            context = state.progressContext(),
            snapshot = snapshot,
        )
    }

    /**
     * Отправляет аналитику полного завершения эпизода один раз для активного источника.
     */
    fun reportEpisodeFullyCompleted(
        state: PlayerState.State,
        positionMs: Long,
        durationMs: Long,
    ) {
        val key = state.completionAnalyticsKey() ?: return
        if (!fullyCompletedAnalyticsSources.add(key)) return

        analytics.eventEpisodeFullyCompleted(
            state = state,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
        )
    }

    /**
     * Отправляет аналитику просмотра и готовит запрос на сохранение, если эпизод досмотрен.
     *
     * Возвращает `null`, если прогресс еще не считается просмотренным или событие уже обработано.
     */
    fun watchedProgressRequest(
        state: PlayerState.State,
        positionMs: Long,
        durationMs: Long,
    ): PlayerProgressSaveRequest? {
        val position = positionMs.coerceAtLeast(0L)
        val duration = durationMs.coerceAtLeast(0L)
        if (!isWatchedProgress(position, duration)) return null

        val key = state.completionAnalyticsKey() ?: return null
        if (!completedAnalyticsSources.add(key)) return null

        analytics.eventEpisodeCompleted(
            state = state,
            positionMs = position,
            durationMs = duration,
        )

        val snapshot = state.progressSnapshot(position, duration) ?: return null
        return PlayerProgressSaveRequest(
            context = state.progressContext(),
            snapshot = snapshot,
            remoteVideoId = state.remoteVideoId(),
        )
    }

    /** Копит реально проигранную секунду активного видео (тик плеера ~1с). */
    fun recordWatchedTick(state: PlayerState.State, positionMs: Long, durationMs: Long) {
        progressHandler.recordWatchedSecond(
            videoId = state.remoteVideoId(),
            positionMs = positionMs,
            durationMs = durationMs,
        )
    }

    suspend fun bindAccount() = progressHandler.bindAccount()

    /** Выполняет сохранение прогресса просмотра. */
    suspend fun saveProgress(request: PlayerProgressSaveRequest) {
        progressHandler.saveProgress(
            context = request.context,
            snapshot = request.snapshot,
            remoteVideoId = request.remoteVideoId,
            forceRemoteSync = request.forceRemoteSync,
            leaving = request.leaving,
        )
    }

    /** Выполняет сохранение точки продолжения просмотра. */
    suspend fun saveContinueTarget(request: PlayerContinueTargetRequest) {
        progressHandler.saveContinueTarget(
            context = request.context,
            snapshot = request.snapshot,
        )
    }

    /** Скрывает тайтл из Continue Watching, не удаляя историю просмотра серий. */
    suspend fun suppressContinueWatchingDisplay(state: PlayerState.State) {
        progressHandler.suppressContinueWatchingDisplay(state.progressContext())
    }

    suspend fun shouldSuggestNextEpisodeOnWatched(): Boolean =
        progressHandler.shouldSuggestNextEpisodeOnWatched()
}

/** Запрос на сохранение прогресса просмотра. */
internal data class PlayerProgressSaveRequest(
    val context: PlayerProgressContext,
    val snapshot: PlayerProgressSnapshot,
    /** Id видео на сервере Yani; `0` — аналога нет (источник 4K без пары), прогресс только локальный. */
    val remoteVideoId: Int,
    val forceRemoteSync: Boolean = false,
    /** Уход с плеера или из приложения: отправка через очередь мутаций, переживает смерть процесса. */
    val leaving: Boolean = false,
)

/** Запрос на сохранение точки продолжения просмотра. */
internal data class PlayerContinueTargetRequest(
    val context: PlayerProgressContext,
    val snapshot: PlayerProgressSnapshot,
)
