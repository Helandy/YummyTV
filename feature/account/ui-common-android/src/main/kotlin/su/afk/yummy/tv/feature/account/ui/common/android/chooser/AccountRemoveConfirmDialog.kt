package su.afk.yummy.tv.feature.account.ui.common.android.chooser

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_cancel
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_action
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_message
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_confirm_title
/** Диалог подтверждения удаления сохранённого аккаунта с устройства (общий для ТВ и Mobile). */
@Composable
fun AccountRemoveConfirmDialog(
    nickname: String,
    isTelevision: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (isTelevision) {
        val cancelFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { cancelFocusRequester.requestFocus() }
        }
        TvAlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.onPreviewKeyEvent {
                if (it.key != Key.Escape) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown) onDismiss()
                true
            },
            title = { Text(stringResource(Res.string.account_remove_viewer_confirm_title)) },
            text = { Text(stringResource(Res.string.account_remove_viewer_confirm_message, nickname)) },
            buttons = {
                TvDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(cancelFocusRequester),
                ) {
                    Text(stringResource(Res.string.account_remove_viewer_cancel))
                }
                TvDialogButton(
                    onClick = onConfirm,
                    destructive = true,
                ) {
                    Text(stringResource(Res.string.account_remove_viewer_confirm_action))
                }
            },
        )
    } else {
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
}

@TvScreenPreview
@Composable
private fun AccountRemoveConfirmDialogTvPreview() = ScreenPreviewTheme {
    AccountRemoveConfirmDialog(
        nickname = "etozhesandy",
        isTelevision = true,
        onConfirm = {},
        onDismiss = {},
    )
}
