package su.afk.yummy.tv.feature.collection.ui.mobile.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_delete_dialog_message
import su.afk.yummy.tv.feature.collection.resources.collection_delete_dialog_title
@Composable
internal fun MobileDeleteCollectionDialog(
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = { Text(stringResource(Res.string.collection_delete_dialog_title)) },
        confirmText = androidStringResource(CoreR.string.common_delete),
        onConfirm = onConfirm,
        confirmEnabled = !isDeleting,
        confirmLoading = isDeleting,
        dismissText = androidStringResource(CoreR.string.common_cancel),
        onDismiss = onDismiss,
        dismissEnabled = !isDeleting,
        content = { Text(stringResource(Res.string.collection_delete_dialog_message)) },
    )
}
