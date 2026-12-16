package su.afk.yummy.tv.feature.account.registration

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.RegisterUserUseCase

internal fun createAndroidRegistrationViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    registerUserUseCase: RegisterUserUseCase,
): RegistrationViewModel = RegistrationViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    registerUserUseCase = registerUserUseCase,
)
