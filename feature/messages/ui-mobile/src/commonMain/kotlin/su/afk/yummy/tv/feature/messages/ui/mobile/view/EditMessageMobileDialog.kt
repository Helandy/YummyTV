package su.afk.yummy.tv.feature.messages.ui.mobile.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.mobile.imeDialogProperties
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_edit_title
import su.afk.yummy.tv.feature.messages.resources.messages_save
@Composable
internal fun EditMessageMobileDialog(
    text: String,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        properties = imeDialogProperties(),
        title = { Text(stringResource(Res.string.messages_edit_title)) },
        confirmText = stringResource(Res.string.messages_save),
        onConfirm = onConfirm,
        confirmEnabled = enabled && text.isNotBlank(),
        dismissText = stringResource(DesignSystemRes.string.common_cancel),
        onDismiss = onDismiss,
        dismissEnabled = enabled,
        content = {
            Column(modifier = Modifier.imePadding()) {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    value = text,
                    onValueChange = onTextChange,
                    enabled = enabled,
                    minLines = 3,
                    maxLines = 8,
                )
            }
        },
    )
}
