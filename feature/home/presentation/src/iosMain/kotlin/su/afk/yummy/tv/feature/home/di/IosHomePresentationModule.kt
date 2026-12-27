package su.afk.yummy.tv.feature.home.di

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.IHomeNavigator
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.navigator.HomeNavigator
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel

val iosHomePresentationModule = module {
    includes(featureHomeCommonPresentationModule)
    factory<HomePreviewChannelBridge> {
        object : HomePreviewChannelBridge {
            override val isSupported: Boolean = false
            override val previewChannelBrowsable: StateFlow<Boolean> = MutableStateFlow(false)
            override fun requestPreviewChannelBrowsable() = Unit
        }
    }
    factory {
        ContinueWatchingLaunchViewModelFactory { destination ->
            ContinueWatchingLaunchViewModel(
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
    factory { HomeNavigator() }
    factory {
        HomeRecommendationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            getCachedHomeFeed = get(),
            settingsStore = get(),
            analytics = get(),
        )
    }
    single<IHomeNavigator> { get<HomeNavigator>() }
}
