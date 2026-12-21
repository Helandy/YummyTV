package su.afk.yummy.tv.feature.collection.ui.tv.view

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_delete_dialog_message
import su.afk.yummy.tv.feature.collection.resources.collection_delete_dialog_title
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

@Composable
internal fun TvDeleteCollectionDialog(
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocusRequester.requestFocus() }

    TvAlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = { Text(stringResource(Res.string.collection_delete_dialog_title)) },
        text = { Text(stringResource(Res.string.collection_delete_dialog_message)) },
        buttons = {
            TvDialogButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.focusRequester(cancelFocusRequester),
            ) {
                Text(androidStringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(onClick = onConfirm, enabled = !isDeleting, destructive = true) {
                if (isDeleting) {
                    YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(androidStringResource(CoreR.string.common_delete))
                }
            }
        },
    )
}

@TvScreenPreview
@Composable
private fun TvDeleteCollectionDialogPreview() = ScreenPreviewTheme {
    TvDeleteCollectionDialog(
        isDeleting = false,
        onConfirm = {},
        onDismiss = {},
    )
}
