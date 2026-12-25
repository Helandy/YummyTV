package su.afk.yummy.tv.feature.details.ui.mobile.episodes.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheet
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_number
import su.afk.yummy.tv.feature.details.resources.details_mark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_mark_episodes_up_to_watched
import su.afk.yummy.tv.feature.details.resources.details_mobile_add_watch_later
import su.afk.yummy.tv.feature.details.resources.details_mobile_remove_watch_later
import su.afk.yummy.tv.feature.details.resources.details_mobile_unmark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_unmark_episodes_up_to_watched
/** Действия над серией по долгому нажатию: отметка о просмотре и «отложить просмотр». */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun EpisodeActionsSheet(
    action: EpisodesState.EpisodeAction,
    onToggleWatched: () -> Unit,
    onClearWatched: () -> Unit,
    onToggleWatchedUpTo: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onDismiss: () -> Unit,
) {
    BaseBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.details_episode_number, action.episode),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        scrollableContent = true,
    ) {
        EpisodeSheetActionButton(
            text = if (action.isWatched) {
                stringResource(Res.string.details_mobile_unmark_episode_watched)
            } else {
                stringResource(Res.string.details_mark_episode_watched)
            },
            icon = if (action.isWatched) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
            onClick = onToggleWatched,
            iconColor = MaterialTheme.colorScheme.primary,
        )
        if (!action.isWatched && action.hasProgress) {
            EpisodeSheetActionButton(
                text = stringResource(Res.string.details_mobile_unmark_episode_watched),
                icon = Icons.Filled.Visibility,
                onClick = onClearWatched,
                iconColor = MaterialTheme.colorScheme.error,
            )
        }
        EpisodeSheetActionButton(
            text = if (action.isWatched) {
                stringResource(Res.string.details_unmark_episodes_up_to_watched)
            } else {
                stringResource(Res.string.details_mark_episodes_up_to_watched)
            },
            icon = if (action.isWatched) Icons.Filled.RemoveDone else Icons.Filled.DoneAll,
            onClick = onToggleWatchedUpTo,
            iconColor = UpToActionColor,
        )
        EpisodeSheetActionButton(
            text = if (action.isInWatchLater) {
                stringResource(Res.string.details_mobile_remove_watch_later)
            } else {
                stringResource(Res.string.details_mobile_add_watch_later)
            },
            icon = if (action.isInWatchLater) {
                Icons.Filled.BookmarkRemove
            } else {
                Icons.Filled.BookmarkAdd
            },
            onClick = onToggleWatchLater,
            iconColor = MaterialTheme.colorScheme.secondary,
        )
    }
}

/** Яркий бирюзовый: читается и на тёмной, и на светлой теме, в отличие от tertiary. */
private val UpToActionColor = Color(0xFF26C6DA)
