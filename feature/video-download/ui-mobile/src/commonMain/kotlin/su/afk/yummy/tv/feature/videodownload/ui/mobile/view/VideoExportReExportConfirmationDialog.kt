package su.afk.yummy.tv.feature.videodownload.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_export_reexport_dialog_confirm
import su.afk.yummy.tv.feature.videodownload.resources.video_export_reexport_dialog_message
import su.afk.yummy.tv.feature.videodownload.resources.video_export_reexport_dialog_title
@Composable
internal fun VideoExportReExportConfirmationDialog(
    animeTitle: String,
    episode: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.video_export_reexport_dialog_title)) },
        confirmText = stringResource(Res.string.video_export_reexport_dialog_confirm),
        onConfirm = onConfirm,
        dismissText = stringResource(DesignSystemRes.string.common_cancel),
        onDismiss = onDismiss,
        content = {
            Text(
                stringResource(
                    Res.string.video_export_reexport_dialog_message,
                    animeTitle,
                    episode,
                )
            )
        },
    )
}
