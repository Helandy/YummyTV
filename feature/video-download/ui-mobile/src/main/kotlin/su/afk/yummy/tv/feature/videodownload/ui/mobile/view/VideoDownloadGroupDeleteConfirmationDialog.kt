package su.afk.yummy.tv.feature.videodownload.ui.mobile.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_delete_confirm_message
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_delete_confirm_title
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_episodes
import su.afk.yummy.tv.feature.videodownload.ui.mobile.utils.formatDiskSize

@Composable
internal fun VideoDownloadGroupDeleteConfirmationDialog(
    title: String,
    episodeCount: Int,
    occupiedBytes: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(Res.string.video_download_group_delete_confirm_title))
        },
        confirmText = androidStringResource(CoreR.string.common_delete),
        onConfirm = onConfirm,
        destructive = true,
        dismissText = androidStringResource(CoreR.string.common_cancel),
        content = {
            Text(
                stringResource(
                    Res.string.video_download_group_delete_confirm_message,
                    title,
                    pluralStringResource(Res.plurals.video_download_group_episodes, episodeCount, episodeCount),
                    occupiedBytes.formatDiskSize(),
                ),
            )
        },
    )
}
