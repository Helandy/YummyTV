package su.afk.yummy.tv.feature.home.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.launch.createAndroidContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.recommendations.createAndroidHomeRecommendationsViewModel

private object NoOpHomePreviewChannelBridge : HomePreviewChannelBridge

val desktopHomePresentationModule = module {
    factory {
        createAndroidHomeRecommendationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            getCachedHomeFeed = get(),
            settingsStore = get(),
            analytics = get(),
        )
    }
    factory {
        ContinueWatchingLaunchViewModelFactory { destination ->
            createAndroidContinueWatchingLaunchViewModel(
                destination = destination,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                playerNavigator = get(),
                observeContinueWatching = get(),
                resolveContinueWatchingLaunch = get(),
                resolveRequestedPlayback = get(),
                settingsStore = get(),
            )
        }
    }
    factory<HomePreviewChannelBridge> { NoOpHomePreviewChannelBridge }
}
