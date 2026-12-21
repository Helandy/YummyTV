package su.afk.yummy.tv.feature.account.ui.mobile.localauth.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.permissions.LocalNetworkPermissionStep
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_allow
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_later
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_open_settings
import su.afk.yummy.tv.feature.account.resources.account_local_network_permission_title
import su.afk.yummy.tv.feature.account.resources.account_mobile_local_network_permission_blocked_message
import su.afk.yummy.tv.feature.account.resources.account_mobile_local_network_permission_message
/** Объяснение перед системным запросом доступа к локальной сети. */
@Composable
internal fun LocalNetworkPermissionMobileDialog(
    step: LocalNetworkPermissionStep,
    onConfirm: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (step == LocalNetworkPermissionStep.Idle) return

    val isBlocked = step == LocalNetworkPermissionStep.Blocked

    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_local_network_permission_title)) },
        confirmText = stringResource(
                        if (isBlocked) {
                            Res.string.account_local_network_permission_open_settings
                        } else {
                            Res.string.account_local_network_permission_allow
                        },
                    ),
        onConfirm = if (isBlocked) onOpenSettings else onConfirm,
        dismissText = stringResource(Res.string.account_local_network_permission_later),
        onDismiss = onDismiss,
        content = {
            Text(
                stringResource(
                    if (isBlocked) {
                        Res.string.account_mobile_local_network_permission_blocked_message
                    } else {
                        Res.string.account_mobile_local_network_permission_message
                    },
                ),
            )
        },
    )
}
