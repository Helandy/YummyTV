package su.afk.yummy.tv.feature.home.di

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.feature.home.HomeAnalytics
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.handler.HomeAnnouncementHandler
import su.afk.yummy.tv.feature.home.handler.HomeContinueWatchingHandler
import su.afk.yummy.tv.feature.home.handler.HomePromptsHandler
import su.afk.yummy.tv.feature.home.handler.HomeRecommendationHandler

interface HomePreviewChannelBridge {
    val isSupported: Boolean get() = false
    val previewChannelBrowsable: StateFlow<Boolean> get() = MutableStateFlow(false)
    fun requestPreviewChannelBrowsable() = Unit
}

val featureHomeCommonPresentationModule = module {
    factory { HomeAnalytics(tracker = get()) }
    factory {
        HomeAnnouncementHandler(
            settingsStore = get(),
            featureToggleProvider = get(),
            featureToggleUpdateObserver = get(),
            analyticsTracker = get(),
            appVersionName = get<String>(named("appVersionName")),
        )
    }
    factory {
        val resolveLaunch = get<ResolveContinueWatchingLaunchUseCase>()
        HomeContinueWatchingHandler(
            observeContinueWatching = get(),
            removeCachedContinueWatching = get(),
            resolveContinueWatchingLaunch = resolveLaunch::invoke,
            settingsStore = get(),
        )
    }
    factory { HomePromptsHandler(settingsStore = get()) }
    factory { HomeRecommendationHandler(settingsStore = get(), setAnimeRecommendationIgnored = get()) }
    factory {
        val settingsStore = get<SettingsStore>()
        HomeViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            collectionNavigator = get(),
            reviewsNavigator = get(),
            scheduleNavigator = get(),
            catalogSearchOpener = get(),
            playerNavigator = get(),
            getHomeFeed = get(),
            getCachedHomeFeed = get(),
            refreshHomeFeed = get(),
            refreshRemoteContinueWatching = get(),
            observeLibraryNewEpisodeAnimeIds = get(),
            observeWatchedEpisodes = get(),
            getRecentlyAiredSchedule = get(),
            appClock = get(),
            settingsStore = settingsStore,
            appearance = settingsStore,
            lifecycle = settingsStore,
            previewChannel = get(),
            analytics = get(),
            continueWatchingHandler = get(),
            recommendationHandler = get(),
            promptsHandler = get(),
            announcementHandler = get(),
            connectivityMonitor = get(),
        )
    }
}
