package su.afk.yummy.tv.feature.library.view

import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.feature.library.presentation.R
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

/** Подтверждение удаления тайтла из списка Библиотеки на ТВ; по умолчанию фокус на «Удалить». */
@Composable
internal fun LibraryTvRemoveConfirmDialog(
    title: String,
    listTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val confirmFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { confirmFocusRequester.requestFocus() } }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.library_mobile_remove_title)) },
        text = { Text(stringResource(R.string.library_mobile_remove_message, title, listTitle)) },
        buttons = {
            TvDialogButton(onClick = onDismiss) {
                Text(stringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(
                onClick = onConfirm,
                destructive = true,
                modifier = Modifier.focusRequester(confirmFocusRequester),
            ) {
                Text(text = stringResource(CoreR.string.common_delete))
            }
        },
    )
}

@TvScreenPreview
@Composable
private fun LibraryTvRemoveConfirmDialogPreview() = ScreenPreviewTheme {
    LibraryTvRemoveConfirmDialog(
        title = "Стальной алхимик: Братство",
        listTitle = "Смотрю",
        onConfirm = {},
        onDismiss = {},
    )
}
