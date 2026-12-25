package su.afk.yummy.tv.feature.account.ui.tv.view.auth

import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.permissions.LocalNetworkPermissionStep
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_allow
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_blocked_message
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_later
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_message
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_open_settings
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_title
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding

/**
 * Объяснение перед системным запросом доступа к локальной сети: пульт не подскажет,
 * зачем приложению сеть, поэтому говорим об этом сами.
 */
@Composable
internal fun LocalNetworkPermissionTvDialog(
    step: LocalNetworkPermissionStep,
    onConfirm: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (step == LocalNetworkPermissionStep.Idle) return

    val isBlocked = step == LocalNetworkPermissionStep.Blocked
    // Без явного запроса фокус уходит из диалога и открывается боковое меню.
    val confirmFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isBlocked) { requestFocusUntilTimeout(confirmFocusRequester) }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_local_network_permission_title)) },
        text = {
            Text(
                stringResource(
                    if (isBlocked) {
                        Res.string.account_local_network_permission_blocked_message
                    } else {
                        Res.string.account_local_network_permission_message
                    },
                ),
            )
        },
        buttons = {
            TvDialogButton(onClick = onDismiss) {
                Text(stringResource(Res.string.account_local_network_permission_later))
            }
            TvDialogButton(
                onClick = if (isBlocked) onOpenSettings else onConfirm,
                modifier = Modifier.focusRequester(confirmFocusRequester),
            ) {
                Text(
                    stringResource(
                        if (isBlocked) {
                            Res.string.account_local_network_permission_open_settings
                        } else {
                            Res.string.account_local_network_permission_allow
                        },
                    ),
                )
            }
        },
    )
}

@TvScreenPreview
@Composable
private fun LocalNetworkPermissionTvDialogPreview() = ScreenPreviewTheme {
    LocalNetworkPermissionTvDialog(
        step = LocalNetworkPermissionStep.Rationale,
        onConfirm = {},
        onOpenSettings = {},
        onDismiss = {},
    )
}
