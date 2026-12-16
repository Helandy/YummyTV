package su.afk.yummy.tv.feature.home.di

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.HomeAnalytics
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.handler.HomeAnnouncementHandler
import su.afk.yummy.tv.feature.home.handler.HomeContinueWatchingHandler
import su.afk.yummy.tv.feature.home.handler.HomePromptsHandler
import su.afk.yummy.tv.feature.home.handler.HomeRecommendationHandler
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_continue_watching_removed
import su.afk.yummy.tv.feature.home.resources.home_load_error
import su.afk.yummy.tv.feature.home.resources.home_next_episode_unavailable_toast
import su.afk.yummy.tv.feature.home.resources.home_recommendation_auth_required
import su.afk.yummy.tv.feature.home.resources.home_recommendation_error
import su.afk.yummy.tv.feature.home.resources.home_recommendation_hidden
import su.afk.yummy.tv.feature.home.resources.home_refresh_error
import su.afk.yummy.tv.feature.home.resources.home_remote_continue_progress_toast
import su.afk.yummy.tv.feature.home.resources.home_section_my_new_episodes
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator

interface HomePreviewChannelBridge {
    val isSupported: Boolean get() = false
    val previewChannelBrowsable: StateFlow<Boolean> get() = MutableStateFlow(false)
    fun requestPreviewChannelBrowsable() = Unit
}

private object NoOpHomePreviewChannelBridge : HomePreviewChannelBridge

private fun formatMillisClock(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

val featureHomeCommonPresentationModule = module {
    factory { HomeAnalytics(tracker = get()) }
    factory {
        HomeAnnouncementHandler(
            settingsStore = get(),
            featureToggleProvider = get(),
            featureToggleUpdateObserver = get(),
            analyticsTracker = get(),
            appVersionName = getOrNull<String>(named("appVersionName")) ?: "",
        )
    }
    factory {
        val resolveLaunch = getOrNull<ResolveContinueWatchingLaunchUseCase>()
        HomeContinueWatchingHandler(
            observeContinueWatching = get(),
            removeCachedContinueWatching = get(),
            resolveContinueWatchingLaunch = { item, refresh ->
                resolveLaunch?.invoke(item, refresh)
            },
            settingsStore = get(),
        )
    }
    factory { HomePromptsHandler(settingsStore = get()) }
    factory { HomeRecommendationHandler(settingsStore = get(), setAnimeRecommendationIgnored = get()) }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val collectionNavigator = get<ICollectionNavigator>()
        val reviewsNavigator = get<IReviewsNavigator>()
        val scheduleNavigator = get<IScheduleNavigator>()
        val catalogSearchOpener = get<ICatalogSearchOpener>()
        val playerNavigator = get<IPlayerNavigator>()
        val settingsStore = get<SettingsStore>()
        val previewChannel = getOrNull<HomePreviewChannelBridge>() ?: NoOpHomePreviewChannelBridge
        HomeViewModel(
            errorHandler = get(),
            retryStorage = get(),
            navigateRecommendations = { nav.navigate(HomeRecommendationsDestination) },
            navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            navigateCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
            navigateCollections = { nav.navigate(collectionNavigator.getCollectionsCatalogDest()) },
            navigateReviews = { nav.navigate(reviewsNavigator.feed()) },
            navigateSchedule = { nav.navigate(scheduleNavigator.getScheduleDest()) },
            navigateSearch = { catalogSearchOpener.openSearch() },
            getHomeFeed = get(),
            getCachedHomeFeed = get(),
            refreshHomeFeed = get(),
            refreshRemoteContinueWatching = get(),
            observeLibraryNewEpisodeAnimeIds = get(),
            observeWatchedEpisodes = get(),
            getRecentlyAiredSchedule = get(),
            appClock = get(),
            textContinueWatchingRemoved = { runBlocking { getString(Res.string.home_continue_watching_removed) } },
            textNextEpisodeUnavailableToast = { runBlocking { getString(Res.string.home_next_episode_unavailable_toast, it) } },
            textRecommendationAuthRequired = { runBlocking { getString(Res.string.home_recommendation_auth_required) } },
            textRecommendationError = { runBlocking { getString(Res.string.home_recommendation_error) } },
            textRecommendationHidden = { runBlocking { getString(Res.string.home_recommendation_hidden) } },
            textRefreshError = { runBlocking { getString(Res.string.home_refresh_error) } },
            textSectionMyNewEpisodes = { runBlocking { getString(Res.string.home_section_my_new_episodes) } },
            progressText = { progress ->
                runBlocking {
                    getString(
                        Res.string.home_remote_continue_progress_toast,
                        progress.episode,
                        formatMillisClock(progress.positionMs),
                    )
                }
            },
            loadError = UiText.ComposeRes(Res.string.home_load_error),
            navigatePlayer = { nav.navigate(playerNavigator.getPlayerDest(it)) },
            settingsStore = settingsStore,
            appearance = settingsStore,
            lifecycle = settingsStore,
            supportsPreview = previewChannel.isSupported,
            channelBrowsable = previewChannel.previewChannelBrowsable,
            requestChannel = previewChannel::requestPreviewChannelBrowsable,
            analytics = get(),
            continueWatchingHandler = get(),
            recommendationHandler = get(),
            promptsHandler = get(),
            announcementHandler = get(),
        )
    }
}
