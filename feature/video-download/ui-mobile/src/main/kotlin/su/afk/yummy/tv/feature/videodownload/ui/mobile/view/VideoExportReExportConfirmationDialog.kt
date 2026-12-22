package su.afk.yummy.tv.feature.videodownload.ui.mobile.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.R as CoreR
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
        dismissText = androidStringResource(CoreR.string.common_cancel),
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
