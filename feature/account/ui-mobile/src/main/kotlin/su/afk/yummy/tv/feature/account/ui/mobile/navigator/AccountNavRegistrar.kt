package su.afk.yummy.tv.feature.account.ui.mobile.navigator

import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.di.appViewModelWithParams
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IMobileAccountEntry
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthViewModel
import su.afk.yummy.tv.feature.account.ui.mobile.account.AccountMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.localauth.LocalAuthMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.mysubscriptions.MySubscriptionsMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.notifications.AccountNotificationsMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.passwordreset.PasswordResetMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.ProfileEditMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.registration.RegistrationMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.userprofile.UserProfileMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.userprofile.UserProfileResolverMobileScreen
import su.afk.yummy.tv.feature.account.ui.mobile.usersearch.UserSearchMobileScreen
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.navigator.AccountDestination
import su.afk.yummy.tv.feature.account.notifications.NotificationsViewModel
import su.afk.yummy.tv.feature.account.navigator.AccountNotificationsDestination
import su.afk.yummy.tv.feature.account.navigator.LocalAuthDestination
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.account.navigator.PasswordResetDestination
import su.afk.yummy.tv.feature.account.navigator.ProfileEditDestination
import su.afk.yummy.tv.feature.account.navigator.RegistrationDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileByNicknameDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileDestination
import su.afk.yummy.tv.feature.account.navigator.UserSearchDestination
import su.afk.yummy.tv.feature.account.friends.FriendsViewModel
import su.afk.yummy.tv.feature.account.ui.mobile.friends.FriendsMobileScreen
import su.afk.yummy.tv.feature.account.navigator.FriendsDestination
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetViewModel
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditViewModel
import su.afk.yummy.tv.feature.account.registration.RegistrationViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.usersearch.UserSearchViewModel

class AccountNavRegistrar() : IMobileAccountEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<AccountDestination> {
                val viewModel = appViewModel<AccountViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    AccountMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<AccountNotificationsDestination> {
                val viewModel = appViewModel<NotificationsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    AccountNotificationsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<UserProfileDestination> { dest ->
                val viewModel = appViewModel<UserProfileViewModel, UserProfileViewModel.Factory>(
                    key = "mobile-user-profile-${dest.userId}",
                    creationCallback = { factory -> factory.create(dest.userId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    UserProfileMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<UserProfileByNicknameDestination> { dest ->
                val viewModel = appViewModelWithParams<UserProfileResolverViewModel>(
                    key = "mobile-user-profile-nickname-${dest.nickname}",
                    parameters = { parametersOf(dest.nickname) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    UserProfileResolverMobileScreen(state, effect, onEvent)
                }
            }
            entry<MySubscriptionsDestination> {
                val viewModel = appViewModel<MySubscriptionsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    MySubscriptionsMobileScreen(state, effect, onEvent)
                }
            }
            entry<FriendsDestination> { dest ->
                val viewModel = appViewModel<FriendsViewModel, FriendsViewModel.Factory>(
                    key = "mobile-friends-${dest.userId}",
                    creationCallback = { factory -> factory.create(dest.userId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    FriendsMobileScreen(state, effect, onEvent)
                }
            }
            entry<UserSearchDestination> {
                val viewModel = appViewModel<UserSearchViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    UserSearchMobileScreen(state, effect, onEvent)
                }
            }
            entry<ProfileEditDestination> {
                val viewModel = appViewModel<ProfileEditViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ProfileEditMobileScreen(state, effect, onEvent)
                }
            }
            entry<PasswordResetDestination> {
                val viewModel = appViewModel<PasswordResetViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    PasswordResetMobileScreen(state, effect, onEvent)
                }
            }
            entry<LocalAuthDestination> {
                val viewModel = appViewModel<LocalAuthViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    LocalAuthMobileScreen(state, effect, onEvent)
                }
            }
            entry<RegistrationDestination> {
                val viewModel = appViewModel<RegistrationViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    RegistrationMobileScreen(state, effect, onEvent)
                }
            }
        }
}
