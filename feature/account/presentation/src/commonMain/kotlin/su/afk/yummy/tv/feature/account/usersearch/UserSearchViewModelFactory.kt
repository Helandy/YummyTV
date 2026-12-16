package su.afk.yummy.tv.feature.account.usersearch

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.SearchUsersUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator

internal fun createAndroidUserSearchViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    accountNavigator: IAccountNavigator,
    searchUsers: SearchUsersUseCase,
): UserSearchViewModel = UserSearchViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openUserProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
    openUserProfileByNickname = { nav.navigate(accountNavigator.getUserProfileByNicknameDest(it)) },
    searchUsers = searchUsers,
)
