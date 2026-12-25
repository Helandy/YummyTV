package su.afk.yummy.tv.feature.account.ui.mobile.account.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.AccountMobileQuickAction
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_downloaded_episodes
import su.afk.yummy.tv.feature.account.resources.account_faq_group
import su.afk.yummy.tv.feature.account.resources.account_settings
import su.afk.yummy.tv.feature.account.resources.account_tab_notifications
/**
 * Быстрые действия верхнего ряда экрана аккаунта: FAQ, настройки, скачанное, а для вошедшего
 * пользователя ещё и уведомления. [lastActionFocusRequester] получает последняя кнопка ряда,
 * чтобы фокус со вкладок снизу поднимался на неё.
 */
@Composable
internal fun accountMobileQuickActions(
    state: AccountState.State,
    onEvent: (AccountState.Event) -> Unit,
    lastActionFocusRequester: FocusRequester?,
): List<AccountMobileQuickAction> {
    val faq = AccountMobileQuickAction(
        key = "faq",
        title = stringResource(Res.string.account_faq_group),
        icon = Icons.AutoMirrored.Outlined.HelpOutline,
        onClick = { onEvent(AccountState.Event.FaqSelected) },
    )
    val settings = AccountMobileQuickAction(
        key = "settings",
        title = stringResource(Res.string.account_settings),
        icon = Icons.Outlined.Settings,
        onClick = { onEvent(AccountState.Event.SettingsSelected) },
    )
    val downloaded = AccountMobileQuickAction(
        key = "downloaded_episodes",
        title = stringResource(Res.string.account_downloaded_episodes),
        icon = Icons.Outlined.VideoLibrary,
        onClick = { onEvent(AccountState.Event.DownloadedEpisodesSelected) },
        focusRequester = lastActionFocusRequester.takeUnless { state.isSignedIn },
    )
    if (!state.isSignedIn) return listOf(faq, settings, downloaded)

    val notifications = AccountMobileQuickAction(
        key = "notifications",
        title = stringResource(Res.string.account_tab_notifications),
        icon = Icons.Outlined.Notifications,
        onClick = { onEvent(AccountState.Event.NotificationsSelected) },
        focusRequester = lastActionFocusRequester,
        badgeCount = state.unreadNotificationCount,
    )
    return listOf(faq, settings, downloaded, notifications)
}
