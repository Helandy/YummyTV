@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.view.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.core.designsystem.seasonal.ChristmasTree
import su.afk.yummy.tv.core.designsystem.seasonal.rememberSeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.domain.account.model.UserProfileSex
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_logout
import su.afk.yummy.tv.feature.account.resources.account_logout_confirm_message
import su.afk.yummy.tv.feature.account.resources.account_logout_confirm_title
import su.afk.yummy.tv.feature.account.resources.account_switch_viewer
import su.afk.yummy.tv.feature.account.resources.account_unknown_user
import su.afk.yummy.tv.feature.account.resources.account_unread_count
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.LocalOpenAccountChooser
import su.afk.yummy.tv.feature.account.ui.common.android.utils.formatProfileDate
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAvatar
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
internal fun AccountHeader(
    state: AccountState.State,
    onEvent: (AccountState.Event) -> Unit,
    // Вниз с «Выйти» — на выбранный таб, иначе фокус улетает в первую карточку статистики.
    downFocusRequester: FocusRequester? = null,
    logoutFocusRequester: FocusRequester = remember { FocusRequester() },
    modifier: Modifier = Modifier,
) {
    val summary = state.profileSummary
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val scope = rememberCoroutineScope()
    var showLogoutConfirm by remember { mutableStateOf(false) }

    fun requestMainMenuFocus(): Boolean {
        val requester = mainMenuFocusRequester ?: return false
        scope.launch { requestFocusUntilTimeout(requester) }
        return true
    }

    AccountBanner(
        bannerUrl = summary?.bannerUrl,
        bannerWideUrl = summary?.bannerWideUrl,
        modifier = modifier,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val season = rememberSeasonalTheme()
            // Сохраняем место под аватар, имя и кнопки; при тесной шапке украшение скрывается.
            val showTree = season == SeasonalTheme.NEW_YEAR && maxWidth >= 520.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                AccountAvatar(
                    avatarUrl = summary?.avatarUrl?.ifBlank {
                        null
                    } ?: state.avatarUrl,
                    nickname = state.nickname,
                )
                Column(
                    modifier = Modifier.weight(1f).testTag("tv_profile_identity_column"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = summary?.nickname?.ifBlank { null }
                            ?: state.nickname.ifBlank { stringResource(Res.string.account_unknown_user) },
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = if (showTree) Int.MAX_VALUE else 1,
                        overflow = if (showTree) TextOverflow.Clip else TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        summary?.let { AccountHeaderProfileMeta(summary = it) }
                        val unreadCount = state.unreadNotificationCount
                        if (unreadCount > 0) {
                            AccountHeaderMetaLine(
                                icon = Icons.Filled.Notifications,
                                value = stringResource(Res.string.account_unread_count, unreadCount),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (summary != null && summary.about.isNotBlank()) {
                        Text(
                            text = summary.about,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 760.dp),
                        )
                    }
                }
                if (showTree) {
                    ChristmasTree(
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(320f / 420f)
                            .testTag("tv_profile_christmas_tree"),
                    )
                }
                val openChooser = LocalOpenAccountChooser.current
                val switchFocus = remember { FocusRequester() }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (openChooser != null) {
                        AccountAction(
                            label = stringResource(Res.string.account_switch_viewer),
                            icon = Icons.Filled.Person,
                            iconOnly = true,
                            onClick = openChooser,
                            onDirectionLeft = ::requestMainMenuFocus,
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("tv_account_switch")
                                .focusRequester(switchFocus)
                                .focusProperties {
                                    down = logoutFocusRequester
                                    mainMenuFocusRequester?.let { left = it }
                                },
                        )
                    }
                    AccountAction(
                        label = stringResource(Res.string.account_logout),
                        icon = Icons.AutoMirrored.Filled.Logout,
                        iconOnly = true,
                        onClick = { showLogoutConfirm = true },
                        onDirectionLeft = ::requestMainMenuFocus,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("tv_account_logout")
                            .focusRequester(logoutFocusRequester)
                            .focusProperties {
                                if (openChooser != null) up = switchFocus
                                downFocusRequester?.let { down = it }
                                mainMenuFocusRequester?.let { left = it }
                            },
                    )
                }
            }
        }
    }

    if (showLogoutConfirm) {
        AccountLogoutConfirmTvDialog(
            onConfirm = {
                showLogoutConfirm = false
                onEvent(AccountState.Event.LogoutSelected)
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }
}

@Composable
private fun AccountLogoutConfirmTvDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_logout_confirm_title)) },
        text = { Text(stringResource(Res.string.account_logout_confirm_message)) },
        buttons = {
            TvDialogButton(onClick = onDismiss) {
                Text(androidStringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(
                onClick = onConfirm,
                destructive = true,
            ) {
                Text(stringResource(Res.string.account_logout))
            }
        },
    )
}

@TvScreenPreview
@Composable
private fun AccountLogoutConfirmTvDialogPreview() = ScreenPreviewTheme {
    AccountLogoutConfirmTvDialog(
        onConfirm = {},
        onDismiss = {},
    )
}

@Composable
private fun AccountHeaderProfileMeta(summary: UserProfileSummary) {
    AccountHeaderMetaLine(
        icon = Icons.Filled.CalendarMonth,
        value = summary.registerDateSeconds.formatProfileDate(),
    )
    AccountHeaderMetaLine(
        icon = Icons.Filled.Cake,
        value = summary.birthDateSeconds.formatProfileDate(),
    )
    if (summary.sex != UserProfileSex.UNKNOWN) {
        AccountHeaderMetaLine(
            icon = Icons.Filled.Person,
            value = summary.sex.label(),
        )
    }
}

@Composable
private fun AccountHeaderMetaLine(
    icon: ImageVector,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    if (value.isBlank()) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
