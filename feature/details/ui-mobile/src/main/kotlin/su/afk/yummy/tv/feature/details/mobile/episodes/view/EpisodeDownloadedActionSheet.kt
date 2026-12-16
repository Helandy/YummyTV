package su.afk.yummy.tv.feature.details.mobile.episodes.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_number
import su.afk.yummy.tv.feature.details.resources.details_mobile_delete_downloaded_episode
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_open_downloads_action
import su.afk.yummy.tv.feature.details.resources.details_mobile_play_downloaded_episode
import su.afk.yummy.tv.feature.details.resources.details_mobile_redownload_dubbing
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun EpisodeDownloadedActionSheet(
    action: EpisodesState.DownloadedEpisodeAction,
    onPlay: () -> Unit,
    onRedownloadDubbing: () -> Unit,
    onOpenDownloads: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showDeleteConfirmation by rememberSaveable(action.downloadId) { mutableStateOf(false) }

    BaseBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(
            Res.string.details_episode_number,
            action.episode,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        scrollableContent = true,
    ) {
        EpisodeDownloadedInfoCard(action)
        EpisodeSheetActionButton(
            text = stringResource(Res.string.details_mobile_play_downloaded_episode),
            icon = Icons.Filled.PlayArrow,
            onClick = onPlay,
            color = MaterialTheme.colorScheme.primary,
        )
        EpisodeSheetActionButton(
            text = stringResource(Res.string.details_mobile_episode_open_downloads_action),
            icon = Icons.Filled.Storage,
            onClick = onOpenDownloads,
        )
        if (action.hasAlternativeDubbings) {
            EpisodeSheetActionButton(
                text = stringResource(Res.string.details_mobile_redownload_dubbing),
                icon = Icons.Filled.Refresh,
                onClick = onRedownloadDubbing,
            )
        }
        EpisodeSheetActionButton(
            text = stringResource(Res.string.details_mobile_delete_downloaded_episode),
            icon = Icons.Filled.DeleteOutline,
            onClick = { showDeleteConfirmation = true },
            color = MaterialTheme.colorScheme.error,
        )
    }

    if (showDeleteConfirmation) {
        EpisodeDownloadDeleteConfirmationDialog(
            episode = action.episode,
            onConfirm = {
                showDeleteConfirmation = false
                onDelete()
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }
}
