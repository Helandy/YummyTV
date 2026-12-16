package su.afk.yummy.tv.feature.home.recommendations

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.home.HomeAnalytics

internal fun createAndroidHomeRecommendationsViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    getCachedHomeFeed: GetCachedHomeFeedUseCase,
    settingsStore: SettingsStore,
    analytics: HomeAnalytics,
): HomeRecommendationsViewModel = HomeRecommendationsViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    getCachedHomeFeed = getCachedHomeFeed,
    settingsStore = settingsStore,
    analytics = analytics,
)
