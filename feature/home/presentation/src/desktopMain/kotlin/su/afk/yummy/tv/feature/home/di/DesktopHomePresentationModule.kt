package su.afk.yummy.tv.feature.home.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveRequestedPlaybackUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest

private object NoOpHomePreviewChannelBridge : HomePreviewChannelBridge

val desktopHomePresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        HomeRecommendationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            getCachedHomeFeed = get(),
            settingsStore = get(),
            analytics = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val playerNavigator = get<IPlayerNavigator>()
        val resolveContinueWatchingLaunch = get<ResolveContinueWatchingLaunchUseCase>()
        val resolveRequestedPlayback = get<ResolveRequestedPlaybackUseCase>()
        ContinueWatchingLaunchViewModelFactory { destination ->
            ContinueWatchingLaunchViewModel(
                animeId = destination.animeId,
                explicit = destination.isExplicit,
                errorHandler = get(),
                retryStorage = get(),
                isCurrent = { nav.backStack.lastOrNull() == destination },
                replaceWithLaunch = { launch ->
                    nav.replace(launch?.let { playerNavigator.getPlayerDest(it) } ?: detailsNavigator.getDetailsDest(destination.animeId))
                },
                observeContinueWatching = get(),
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
                settingsStore = get(),
            )
        }
    }
    factory<HomePreviewChannelBridge> { NoOpHomePreviewChannelBridge }
}
