package su.afk.yummy.tv.feature.account.desktop.navigator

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
import su.afk.yummy.tv.feature.account.desktop.AccountDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.AccountNotificationsDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.FriendsDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.LocalAuthDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.MySubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.PasswordResetDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.ProfileEditDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.RegistrationDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.UserProfileDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.UserProfileResolverDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.UserSearchDesktopScreen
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
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination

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
                    onSubscriptions = { nav.navigate(MySubscriptionsDestination) },
                    onGlossary = { nav.navigate(GlossaryDestination) },
                    onUserSearch = { nav.navigate(UserSearchDestination) },
                    onLocalAuth = { nav.navigate(LocalAuthDestination) },
                )
            }
            entry<AccountNotificationsDestination> {
                val presenter = appViewModel<NotificationsViewModel>()
                val state by presenter.state.collectAsState()
                AccountNotificationsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<MySubscriptionsDestination> {
                val presenter = appViewModel<MySubscriptionsViewModel>()
                LaunchedEffect(presenter) { presenter.setEvent(MySubscriptionsState.Event.ScreenShown) }
                val state by presenter.state.collectAsState()
                MySubscriptionsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<UserSearchDestination> {
                val presenter = appViewModel<UserSearchViewModel>()
                val state by presenter.state.collectAsState()
                UserSearchDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<UserProfileDestination> { dest ->
                val presenter = appViewModel<UserProfileViewModel, UserProfileViewModel.Factory>(
                    key = "user-profile-${dest.userId}",
                    creationCallback = { it.create(dest.userId) },
                )
                val state by presenter.state.collectAsState()
                UserProfileDesktopScreen(
                    state = state,
                    onEvent = presenter::setEvent,
                    onOpenFriends = { id -> nav.navigate(FriendsDestination(id)) },
                )
            }
            entry<UserProfileByNicknameDestination> { dest ->
                val presenter = appViewModelWithParams<UserProfileResolverViewModel>(
                    key = "user-profile-nick-${dest.nickname}",
                    parameters = { parametersOf(dest.nickname) },
                )
                val state by presenter.state.collectAsState()
                UserProfileResolverDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<FriendsDestination> { dest ->
                val presenter = appViewModel<FriendsViewModel, FriendsViewModel.Factory>(
                    key = "friends-${dest.userId}",
                    creationCallback = { it.create(dest.userId) },
                )
                val state by presenter.state.collectAsState()
                FriendsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<PasswordResetDestination> {
                val presenter = appViewModel<PasswordResetViewModel>()
                val state by presenter.state.collectAsState()
                PasswordResetDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<ProfileEditDestination> {
                val presenter = appViewModel<ProfileEditViewModel>()
                val state by presenter.state.collectAsState()
                ProfileEditDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            entry<RegistrationDestination> {
                val presenter = appViewModel<RegistrationViewModel>()
                val state by presenter.state.collectAsState()
                RegistrationDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            entry<LocalAuthDestination> {
                val presenter = appViewModel<LocalAuthViewModel>()
                val state by presenter.state.collectAsState()
                LocalAuthDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
        }
}
