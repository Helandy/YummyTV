package su.afk.yummy.tv.feature.home.launch

import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.home.usecase.ObserveContinueWatchingUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveRequestedPlaybackUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest

internal fun createAndroidContinueWatchingLaunchViewModel(
    destination: ContinueWatchingLaunchDestination,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    playerNavigator: IPlayerNavigator,
    observeContinueWatching: ObserveContinueWatchingUseCase,
    resolveContinueWatchingLaunch: ResolveContinueWatchingLaunchUseCase,
    resolveRequestedPlayback: ResolveRequestedPlaybackUseCase,
    settingsStore: SettingsStore,
): ContinueWatchingLaunchViewModel = ContinueWatchingLaunchViewModel(
    animeId = destination.animeId,
    explicit = destination.isExplicit,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    isCurrent = { nav.backStack.lastOrNull() == destination },
    replaceWithLaunch = { launch ->
        nav.replace(launch?.let { playerNavigator.getPlayerDest(it) } ?: detailsNavigator.getDetailsDest(destination.animeId))
    },
    observeContinueWatching = observeContinueWatching,
    resolveContinueWatchingLaunch = resolveContinueWatchingLaunch::invoke,
    resolveRequestedPlayback = {
        resolveRequestedPlayback(
            animeId = destination.animeId,
            episode = destination.episode,
            player = destination.player,
            dubbing = destination.dubbing,
            positionMs = (destination.positionSeconds ?: 0L) * 1_000L,
        )
    },
    settingsStore = settingsStore,
)

fun interface ContinueWatchingLaunchViewModelFactory {
    fun create(destination: ContinueWatchingLaunchDestination): ContinueWatchingLaunchViewModel
}
