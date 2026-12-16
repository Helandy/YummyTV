package su.afk.yummy.tv.feature.account.passwordreset

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.passwordreset.handler.PasswordResetHandler

internal fun createAndroidPasswordResetViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    handler: PasswordResetHandler,
): PasswordResetViewModel = PasswordResetViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    handler = handler,
)
