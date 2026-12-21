package su.afk.yummy.tv.feature.collection.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_description_label
import su.afk.yummy.tv.feature.collection.resources.collection_edit_dialog_title
import su.afk.yummy.tv.feature.collection.resources.collection_public_label
import su.afk.yummy.tv.feature.collection.resources.collection_save
import su.afk.yummy.tv.feature.collection.resources.collection_title_label
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

@Composable
internal fun TvCollectionEditDialog(
    title: String,
    description: String,
    isPublic: Boolean,
    isUpdating: Boolean,
    onTitleChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onPublicChanged: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val titleFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { titleFocusRequester.requestFocus() }

    TvAlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        title = { Text(stringResource(Res.string.collection_edit_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester),
                    enabled = !isUpdating,
                    singleLine = true,
                    label = { Text(stringResource(Res.string.collection_title_label)) },
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChanged,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUpdating,
                    minLines = 3,
                    maxLines = 5,
                    label = { Text(stringResource(Res.string.collection_description_label)) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.collection_public_label))
                    Switch(
                        checked = isPublic,
                        onCheckedChange = onPublicChanged,
                        enabled = !isUpdating,
                    )
                }
            }
        },
        buttons = {
            TvDialogButton(onClick = onDismiss, enabled = !isUpdating) {
                Text(androidStringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(onClick = onConfirm, enabled = title.isNotBlank() && !isUpdating) {
                if (isUpdating) {
                    YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.collection_save))
                }
            }
        },
    )
}

@TvScreenPreview
@Composable
private fun TvCollectionEditDialogPreview() = ScreenPreviewTheme {
    TvCollectionEditDialog(
        title = "Любимое аниме",
        description = "Подборка лучших тайтлов для просмотра вечером",
        isPublic = true,
        isUpdating = false,
        onTitleChanged = {},
        onDescriptionChanged = {},
        onPublicChanged = {},
        onConfirm = {},
        onDismiss = {},
    )
}
