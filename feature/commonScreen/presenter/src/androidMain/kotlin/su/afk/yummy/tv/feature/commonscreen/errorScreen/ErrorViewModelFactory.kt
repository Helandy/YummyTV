package su.afk.yummy.tv.feature.commonscreen.errorScreen

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.CommonScreenAnalytics
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination

internal fun createAndroidErrorViewModel(
    dest: CommonScreenDestination.ErrorNavigatorDest,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    navManager: INavigationManager,
    analytics: CommonScreenAnalytics,
): ErrorViewModel = ErrorViewModel(
    initialError = dest.error,
    analyticsParams = dest.analyticsParams,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    navigateBack = { navManager.back() },
    navigateBackTwo = { navManager.backTwo() },
    analytics = analytics,
)

internal fun interface ErrorViewModelFactory {
    fun create(
        dest: CommonScreenDestination.ErrorNavigatorDest,
    ): ErrorViewModel
}
