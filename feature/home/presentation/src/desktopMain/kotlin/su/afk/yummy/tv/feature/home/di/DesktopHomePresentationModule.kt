package su.afk.yummy.tv.feature.home.di

import org.koin.dsl.module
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
    factory<HomePreviewChannelBridge> { NoOpHomePreviewChannelBridge }
}
