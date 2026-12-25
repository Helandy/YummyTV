package su.afk.yummy.tv.feature.videodownload.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.ui.resources.common_delete

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_delete_confirm_message
import su.afk.yummy.tv.feature.videodownload.resources.video_download_delete_confirm_title
@Composable
internal fun VideoDownloadDeleteConfirmationDialog(
    animeTitle: String,
    episode: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(Res.string.video_download_delete_confirm_title, episode))
        },
        confirmText = stringResource(DesignSystemRes.string.common_delete),
        onConfirm = onConfirm,
        destructive = true,
        dismissText = stringResource(DesignSystemRes.string.common_cancel),
        content = {
            Text(stringResource(Res.string.video_download_delete_confirm_message, animeTitle))
        },
    )
}
