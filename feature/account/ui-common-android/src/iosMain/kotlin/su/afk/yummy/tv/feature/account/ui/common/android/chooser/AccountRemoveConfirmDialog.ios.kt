package su.afk.yummy.tv.feature.account.ui.common.android.chooser

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_cancel
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_action
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_message
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_title

@Composable
actual fun AccountRemoveConfirmDialog(
    nickname: String,
    isTelevision: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_remove_viewer_confirm_title)) },
        text = { Text(stringResource(Res.string.account_remove_viewer_confirm_message, nickname)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.account_remove_viewer_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.account_remove_viewer_cancel))
            }
        },
    )
}
