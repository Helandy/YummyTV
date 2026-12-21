package su.afk.yummy.tv.feature.account.ui.mobile.account.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_logout
import su.afk.yummy.tv.feature.account.resources.account_logout_confirm_message
import su.afk.yummy.tv.feature.account.resources.account_logout_confirm_title
@Composable
internal fun AccountMobileLogoutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_logout_confirm_title)) },
        confirmText = stringResource(Res.string.account_logout),
        onConfirm = onConfirm,
        dismissText = androidStringResource(CoreR.string.common_cancel),
        content = { Text(stringResource(Res.string.account_logout_confirm_message)) },
    )
}
