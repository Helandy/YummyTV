package su.afk.yummy.tv.feature.home.handler

import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.usecase.ObserveHomeContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.RemoveCachedContinueWatchingUseCase
import su.afk.yummy.tv.core.model.watching.ContinueWatchingLaunch
import kotlin.time.Duration.Companion.milliseconds

/** Источник и операции блока «Продолжить просмотр». */
internal class HomeContinueWatchingHandler(
    private val observeContinueWatching: ObserveHomeContinueWatchingUseCase,
    private val removeCachedContinueWatching: RemoveCachedContinueWatchingUseCase,
    private val resolveContinueWatchingLaunch: suspend (HomeContinueWatchingItem, Boolean) -> ContinueWatchingLaunch?,
    private val settingsStore: YaniAccountSettingsStore,
) {
    fun observe() = observeContinueWatching()

    /** Ждёт окно отмены и только затем убирает запись насовсем; отмена корутины отменяет удаление. */
    suspend fun commitRemoval(animeId: Int): Result<Unit> {
        delay(UNDO_WINDOW)
        return runSuspendCatching { removeCachedContinueWatching(animeId) }
    }

    /** Цель запуска плеера для [entry]; для авторизованного заодно подтягивает удалённый прогресс. */
    suspend fun resolveLaunch(entry: HomeContinueWatchingItem) = resolveContinueWatchingLaunch(
        entry,
        settingsStore.currentUserId() > 0,
    )

    private companion object {
        /** Окно отмены удаления — чуть дольше короткого снекбара, чтобы кнопка успела сработать. */
        val UNDO_WINDOW = 5_000.milliseconds
    }
}
