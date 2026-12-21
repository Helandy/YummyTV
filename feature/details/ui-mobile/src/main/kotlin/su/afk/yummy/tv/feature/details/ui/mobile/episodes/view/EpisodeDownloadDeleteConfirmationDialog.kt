package su.afk.yummy.tv.feature.details.ui.mobile.episodes.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_delete_downloaded_episode_message
import su.afk.yummy.tv.feature.details.resources.details_mobile_delete_downloaded_episode_title
@Composable
internal fun EpisodeDownloadDeleteConfirmationDialog(
    episode: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MobileAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    Res.string.details_mobile_delete_downloaded_episode_title,
                    episode,
                )
            )
        },
        confirmText = androidStringResource(CoreR.string.common_delete),
        onConfirm = onConfirm,
        destructive = true,
        dismissText = androidStringResource(CoreR.string.common_cancel),
        content = { Text(stringResource(Res.string.details_mobile_delete_downloaded_episode_message)) },
    )
}
