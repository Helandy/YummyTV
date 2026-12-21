package su.afk.yummy.tv.feature.home.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import su.afk.yummy.tv.core.designsystem.dialog.TvDialogActionsFlow
import su.afk.yummy.tv.core.designsystem.focus.TvFocusableButton
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_preview_channel_prompt_accept
import su.afk.yummy.tv.feature.home.resources.home_preview_channel_prompt_dismiss
import su.afk.yummy.tv.feature.home.resources.home_preview_channel_prompt_message
import su.afk.yummy.tv.feature.home.resources.home_preview_channel_prompt_title
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

/** Предложение добавить ряд «Новинки» на главный экран Android TV перед системным запросом. */
@Composable
internal fun HomePreviewChannelPromptDialog(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.tvBackKeyForwarding().widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = stringResource(Res.string.home_preview_channel_prompt_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.home_preview_channel_prompt_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TvDialogActionsFlow {
                    TvFocusableButton(
                        text = stringResource(Res.string.home_preview_channel_prompt_accept),
                        onClick = onAccept,
                    )
                    TvFocusableButton(
                        text = stringResource(Res.string.home_preview_channel_prompt_dismiss),
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}

@TvScreenPreview
@Composable
private fun HomePreviewChannelPromptDialogTvPreview() = ScreenPreviewTheme {
    HomePreviewChannelPromptDialog(
        onAccept = {},
        onDismiss = {},
    )
}
