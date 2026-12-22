package su.afk.yummy.tv.feature.settings.ui.tv.view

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
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_interface_confirm
import su.afk.yummy.tv.feature.settings.resources.settings_interface_confirm_message
import su.afk.yummy.tv.feature.settings.resources.settings_interface_confirm_title
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

@Composable
internal fun TvInterfaceModeConfirmationDialog(
    targetModeLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocusRequester.requestFocus() }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_interface_confirm_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.settings_interface_confirm_message,
                    targetModeLabel,
                ),
            )
        },
        buttons = {
            TvDialogButton(
                onClick = onDismiss,
                modifier = Modifier.focusRequester(cancelFocusRequester),
            ) {
                Text(androidStringResource(CoreR.string.common_cancel))
            }
            TvDialogButton(onClick = onConfirm) {
                Text(stringResource(Res.string.settings_interface_confirm))
            }
        },
    )
}

@TvScreenPreview
@Composable
private fun TvInterfaceModeConfirmationDialogPreview() = ScreenPreviewTheme {
    TvInterfaceModeConfirmationDialog(
        targetModeLabel = "Мобильный",
        onConfirm = {},
        onDismiss = {},
    )
}
