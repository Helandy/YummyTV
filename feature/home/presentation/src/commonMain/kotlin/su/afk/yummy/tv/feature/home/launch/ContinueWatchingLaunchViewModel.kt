package su.afk.yummy.tv.feature.home.launch

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.domain.home.model.hasPlayableTarget
import su.afk.yummy.tv.domain.home.usecase.ObserveContinueWatchingUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveRequestedPlaybackUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest

/**
 * Открывает плеер по записи «продолжить просмотр» тайтла из ярлыка или виджета — так же, как
 * карточка на главной. Нет записи, цели для запуска или запуск не разрешился — детали тайтла.
 * Тост о переключении на серверный прогресс здесь не показываем: экран сразу заменяется плеером.
 */
class ContinueWatchingLaunchViewModel internal constructor(
    private val destination: ContinueWatchingLaunchDestination,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val playerNavigator: IPlayerNavigator,
    private val observeContinueWatching: ObserveContinueWatchingUseCase,
    private val resolveContinueWatchingLaunch: ResolveContinueWatchingLaunchUseCase,
    private val resolveRequestedPlayback: ResolveRequestedPlaybackUseCase,
    private val settingsStore: YaniAccountSettingsStore,
) : BaseViewModel<
    ContinueWatchingLaunchState.State,
    ContinueWatchingLaunchState.Event,
    ContinueWatchingLaunchState.Effect,
    >() {

    override fun createInitialState() = ContinueWatchingLaunchState.State

    init {
        viewModelScope.launch { launch() }
    }

    override fun onEvent(event: ContinueWatchingLaunchState.Event) = Unit

    private suspend fun launch() {
        val target = runSuspendCatching {
            if (destination.isExplicit) {
                resolveRequestedPlayback(
                    animeId = destination.animeId,
                    episode = destination.episode,
                    player = destination.player,
                    dubbing = destination.dubbing,
                    positionMs = (destination.positionSeconds ?: 0L) * 1_000L,
                    refresh = settingsStore.currentUserId() > 0,
                )
            } else {
                val entry = observeContinueWatching().first()
                    .firstOrNull { it.animeId == destination.animeId }
                    ?.takeIf { it.hasPlayableTarget() }
                    ?: return@runSuspendCatching null
                resolveContinueWatchingLaunch(
                    entry,
                    settingsStore.currentUserId() > 0,
                )
            }
        }.getOrNull()
        // Пока шёл запуск, пользователь мог уйти назад или открыть другой ярлык: заменяем только
        // свой экран, иначе плеер встал бы поверх чужого ключа.
        if (nav.backStack.lastOrNull() != destination) return
        nav.replace(
            target?.let { playerNavigator.getPlayerDest(it) }
                ?: detailsNavigator.getDetailsDest(destination.animeId),
        )
    }
}

fun interface ContinueWatchingLaunchViewModelFactory {
    fun create(destination: ContinueWatchingLaunchDestination): ContinueWatchingLaunchViewModel
}
