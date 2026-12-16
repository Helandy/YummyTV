package su.afk.yummy.tv.feature.account.friends

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserFriendsUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator

internal fun createAndroidFriendsViewModel(
    userId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    accountNavigator: IAccountNavigator,
    getUserFriends: GetUserFriendsUseCase,
    getAccountSession: GetAccountSessionUseCase,
    messagesNavigator: IMessagesNavigator,
): FriendsViewModel = FriendsViewModel(
    userId = userId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openUserSearch = { nav.navigate(accountNavigator.getUserSearchDest()) },
    openUserProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
    getUserFriends = getUserFriends,
    getAccountSession = getAccountSession,
    openMessagesDialogs = { nav.navigate(messagesNavigator.dialogs()) },
)
