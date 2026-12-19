package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.feature.account.account.mapper.forAdditionalSignIn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.input.key.key
import org.koin.core.Koin
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.AccountViewModel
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
import su.afk.yummy.tv.feature.account.navigator.FriendsDestination
import su.afk.yummy.tv.feature.account.navigator.LocalAuthDestination
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.account.navigator.UserSearchDestination
import su.afk.yummy.tv.feature.account.notifications.NotificationsViewModel
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetViewModel
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditViewModel
import su.afk.yummy.tv.feature.account.registration.RegistrationViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.usersearch.UserSearchViewModel
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel

@Composable
internal fun UserSearchRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<UserSearchViewModel>() }
        val state by presenter.state.collectAsState()
        UserSearchDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun LocalAuthRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<LocalAuthViewModel>() }
        val state by presenter.state.collectAsState()
        LocalAuthDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun RegistrationRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<RegistrationViewModel>() }
        val state by presenter.state.collectAsState()
        RegistrationDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun ProfileEditRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<ProfileEditViewModel>() }
        val state by presenter.state.collectAsState()
        ProfileEditDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun PasswordResetRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<PasswordResetViewModel>() }
        val state by presenter.state.collectAsState()
        PasswordResetDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun FriendsUserRoute(controller: DesktopAppController, koin: Koin) {
    val userId = checkNotNull(controller.openFriendsUserId)
    key(userId, koin) {
        val presenter = desktopViewModel { koin.get<FriendsViewModel.Factory>().create(userId) }
        val state by presenter.state.collectAsState()
        FriendsDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun UserProfileRoute(controller: DesktopAppController, koin: Koin) {
    val userId = checkNotNull(controller.openUserProfileId)
    key(userId, koin) {
        val presenter = desktopViewModel { koin.get<UserProfileViewModel.Factory>().create(userId) }
        val state by presenter.state.collectAsState()
        UserProfileDesktopScreen(state = state, onEvent = presenter::setEvent, onOpenFriends = { id -> controller.navigate(FriendsDestination(id)) })
    }
}

@Composable
internal fun UserProfileNicknameRoute(controller: DesktopAppController, koin: Koin) {
    val nickname = checkNotNull(controller.openUserProfileNickname)
    key(nickname, koin) {
        val presenter = desktopViewModel { koin.get<UserProfileResolverViewModel.Factory>().create(nickname) }
        val state by presenter.state.collectAsState()
        UserProfileResolverDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun AccountNotificationsRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<NotificationsViewModel>() }
        val state by presenter.state.collectAsState()
        AccountNotificationsDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun MySubscriptionsRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<MySubscriptionsViewModel>() }
        LaunchedEffect(presenter) { presenter.setEvent(MySubscriptionsState.Event.ScreenShown) }
        val subscriptionsState by presenter.state.collectAsState()
        MySubscriptionsDesktopScreen(state = subscriptionsState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun AccountRoute(controller: DesktopAppController, koin: Koin, accountVm: AccountViewModel) {
    LaunchedEffect(Unit) {
        accountVm.setEvent(AccountState.Event.ScreenShown)
    }
    val picker = desktopViewModel { koin.get<AccountChooserViewModel>() }
    val chooser by picker.state.collectAsState()
    LaunchedEffect(picker) { picker.setEvent(AccountChooserState.Event.Start(false)) }
    val adding = chooser.phase == AccountChooserState.State.Phase.SIGN_IN
    val current = if (adding) desktopViewModel { koin.get<AccountViewModel>() } else accountVm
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
        onSubscriptions = { controller.navigate(MySubscriptionsDestination) },
        onGlossary = { controller.navigate(GlossaryDestination) },
        onUserSearch = { controller.navigate(UserSearchDestination) },
        onLocalAuth = { controller.navigate(LocalAuthDestination) },
    )
}
