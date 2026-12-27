package su.afk.yummy.tv.feature.account.ui.desktop.navigator

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.di.appViewModelWithParams
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IDesktopAccountEntry
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.account.mapper.forAdditionalSignIn
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserViewModel
import su.afk.yummy.tv.feature.account.ui.desktop.account.AccountDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.friends.FriendsDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.localauth.LocalAuthDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.mysubscriptions.MySubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.notifications.AccountNotificationsDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.passwordreset.PasswordResetDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.ProfileEditDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.registration.RegistrationDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.UserProfileDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.UserProfileResolverDesktopScreen
import su.afk.yummy.tv.feature.account.ui.desktop.usersearch.UserSearchDesktopScreen
import su.afk.yummy.tv.feature.account.friends.FriendsViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthViewModel
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsState
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.navigator.AccountDestination
import su.afk.yummy.tv.feature.account.navigator.AccountNotificationsDestination
import su.afk.yummy.tv.feature.account.navigator.FriendsDestination
import su.afk.yummy.tv.feature.account.navigator.LocalAuthDestination
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.account.navigator.PasswordResetDestination
import su.afk.yummy.tv.feature.account.navigator.ProfileEditDestination
import su.afk.yummy.tv.feature.account.navigator.RegistrationDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileByNicknameDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileDestination
import su.afk.yummy.tv.feature.account.navigator.UserSearchDestination
import su.afk.yummy.tv.feature.account.notifications.NotificationsViewModel
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetViewModel
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditViewModel
import su.afk.yummy.tv.feature.account.registration.RegistrationViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.usersearch.UserSearchViewModel

class AccountDesktopNavRegistrar : IDesktopAccountEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<AccountDestination> {
                val accountVm = appViewModel<AccountViewModel>(key = "account-primary")
                LaunchedEffect(accountVm) {
                    accountVm.setEvent(AccountState.Event.ScreenShown)
                }
                val picker = appViewModel<AccountChooserViewModel>()
                val chooser by picker.state.collectAsState()
                LaunchedEffect(picker) { picker.setEvent(AccountChooserState.Event.Start(false)) }
                val adding = chooser.phase == AccountChooserState.State.Phase.SIGN_IN
                val current = if (adding) appViewModel<AccountViewModel>(key = "account-adding") else accountVm
                val state by current.state.collectAsState()
                DisposableEffect(current) {
                    onDispose { current.setEvent(AccountState.Event.StopLocalAuthServerSelected) }
                }
                LaunchedEffect(current, state.signInCompleted) {
                    if (adding && state.signInCompleted) picker.setEvent(AccountChooserState.Event.SignInCompleted)
                }
                AccountDesktopScreen(
                    chooser = chooser,
                    onChooser = picker::setEvent,
                    state = if (adding) state.forAdditionalSignIn() else state,
                    effect = current.effect,
                    onEvent = current::setEvent,
                )
            }
            entry<AccountNotificationsDestination> {
                val viewModel = appViewModel<NotificationsViewModel>()
                val state by viewModel.state.collectAsState()
                AccountNotificationsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<MySubscriptionsDestination> {
                val viewModel = appViewModel<MySubscriptionsViewModel>()
                LaunchedEffect(viewModel) { viewModel.setEvent(MySubscriptionsState.Event.ScreenShown) }
                val state by viewModel.state.collectAsState()
                MySubscriptionsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<UserSearchDestination> {
                val viewModel = appViewModel<UserSearchViewModel>()
                val state by viewModel.state.collectAsState()
                UserSearchDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<UserProfileDestination> { dest ->
                val viewModel = appViewModel<UserProfileViewModel, UserProfileViewModel.Factory>(
                    key = "user-profile-${dest.userId}",
                    creationCallback = { it.create(dest.userId) },
                )
                val state by viewModel.state.collectAsState()
                UserProfileDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<UserProfileByNicknameDestination> { dest ->
                val viewModel = appViewModelWithParams<UserProfileResolverViewModel>(
                    key = "user-profile-nick-${dest.nickname}",
                    parameters = { parametersOf(dest.nickname) },
                )
                val state by viewModel.state.collectAsState()
                UserProfileResolverDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<FriendsDestination> { dest ->
                val viewModel = appViewModel<FriendsViewModel, FriendsViewModel.Factory>(
                    key = "friends-${dest.userId}",
                    creationCallback = { it.create(dest.userId) },
                )
                val state by viewModel.state.collectAsState()
                FriendsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<PasswordResetDestination> {
                val viewModel = appViewModel<PasswordResetViewModel>()
                val state by viewModel.state.collectAsState()
                PasswordResetDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<ProfileEditDestination> {
                val viewModel = appViewModel<ProfileEditViewModel>()
                val state by viewModel.state.collectAsState()
                ProfileEditDesktopScreen(state = state, effect = viewModel.effect, onEvent = viewModel::setEvent)
            }
            entry<RegistrationDestination> {
                val viewModel = appViewModel<RegistrationViewModel>()
                val state by viewModel.state.collectAsState()
                RegistrationDesktopScreen(state = state, effect = viewModel.effect, onEvent = viewModel::setEvent)
            }
            entry<LocalAuthDestination> {
                val viewModel = appViewModel<LocalAuthViewModel>()
                val state by viewModel.state.collectAsState()
                LocalAuthDesktopScreen(state = state, effect = viewModel.effect, onEvent = viewModel::setEvent)
            }
        }
}
