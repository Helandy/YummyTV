package su.afk.yummy.tv.feature.home.di

import kotlinx.coroutines.flow.StateFlow
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.feature.home.IHomeNavigator
import su.afk.yummy.tv.feature.home.deeplink.ContinueWatchingDeepLinkResolver
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.launch.createAndroidContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.navigator.HomeNavigator
import su.afk.yummy.tv.feature.home.recommendations.createAndroidHomeRecommendationsViewModel

val featureHomePresentationModule = module {
    includes(featureHomeCommonPresentationModule)
    factory<HomePreviewChannelBridge> {
        val tvIntegration = get<ITvIntegration>()
        object : HomePreviewChannelBridge {
            override val isSupported: Boolean get() = tvIntegration.isSupported
            override val previewChannelBrowsable: StateFlow<Boolean> get() = tvIntegration.previewChannelBrowsable
            override fun requestPreviewChannelBrowsable() = tvIntegration.requestPreviewChannelBrowsable()
        }
    }
    factory { ContinueWatchingDeepLinkResolver() }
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
    factory { HomeNavigator() }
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
    single<IHomeNavigator> { get<HomeNavigator>() }
    factory<DeepLinkResolver>(named("FeatureHomePresentation.bindContinueWatchingDeepLinkResolver")) { get<ContinueWatchingDeepLinkResolver>() }
}
