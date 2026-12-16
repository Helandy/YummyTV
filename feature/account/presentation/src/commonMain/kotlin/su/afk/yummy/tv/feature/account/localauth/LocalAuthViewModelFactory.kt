package su.afk.yummy.tv.feature.account.localauth

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.account.handler.AccountLocalAuthHandler

internal fun createAndroidLocalAuthViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    localAuthHandler: AccountLocalAuthHandler,
    analytics: LocalAuthAnalytics,
): LocalAuthViewModel = LocalAuthViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    localAuthHandler = localAuthHandler,
    analytics = analytics,
)
