package su.afk.yummy.tv.feature.account.userprofile

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.GetUserProfileByNicknameUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator

internal fun createAndroidUserProfileResolverViewModel(
    nickname: String,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    accountNavigator: IAccountNavigator,
    getProfile: GetUserProfileByNicknameUseCase,
): UserProfileResolverViewModel = UserProfileResolverViewModel(
    nickname = nickname,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openUserProfile = { nav.replace(accountNavigator.getUserProfileDest(it)) },
    getProfile = getProfile,
)
