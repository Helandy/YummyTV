package su.afk.yummy.tv.feature.account.common.chooser

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.feature.account.presentation.R

/** Диалог подтверждения удаления сохранённого аккаунта с устройства (общий для ТВ и Mobile). */
@Composable
fun AccountRemoveConfirmDialog(
    nickname: String,
    isTelevision: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dialogModifier = if (isTelevision) {
        Modifier
            .tvBackKeyForwarding()
            .onPreviewKeyEvent {
                if (it.key != Key.Escape) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown) onDismiss()
                true
            }
    } else {
        Modifier
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = dialogModifier,
        title = { Text(stringResource(R.string.account_remove_viewer_confirm_title)) },
        text = { Text(stringResource(R.string.account_remove_viewer_confirm_message, nickname)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.account_remove_viewer_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.account_remove_viewer_cancel))
            }
        },
    )
}
