package su.afk.yummy.tv.feature.details.ui.tv.episodes.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.collections.immutable.persistentListOf
import su.afk.yummy.tv.core.designsystem.focus.TvRetryButton
import su.afk.yummy.tv.core.designsystem.focus.consumeLongPressRelease
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_number
import su.afk.yummy.tv.feature.details.resources.details_mark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_mark_episodes_up_to_watched
import su.afk.yummy.tv.feature.details.resources.details_tv_unmark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_unmark_episodes_up_to_watched
import su.afk.yummy.tv.core.designsystem.R as CoreR

/** Действия над серией по удержанию OK на карточке: пока это только отметка о просмотре. */
@Composable
internal fun EpisodeActionsTvDialog(
    action: EpisodesState.EpisodeAction,
    onToggleWatched: () -> Unit,
    onClearWatched: () -> Unit,
    onToggleWatchedUpTo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dismissFocusRequester = remember { FocusRequester() }
    // По умолчанию фокус на «Отмена» — отметка не должна срабатывать случайным нажатием OK.
    LaunchedEffect(Unit) {
        runCatching { dismissFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .tvBackKeyForwarding()
                .widthIn(max = 560.dp)
                .consumeLongPressRelease(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = stringResource(
                        Res.string.details_episode_number,
                        action.episode,
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                EpisodeActionsFlow {
                    TvRetryButton(
                        text = androidStringResource(CoreR.string.common_cancel),
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(dismissFocusRequester),
                    )
                    TvRetryButton(
                        text = if (action.isWatched) {
                            stringResource(Res.string.details_tv_unmark_episode_watched)
                        } else {
                            stringResource(Res.string.details_mark_episode_watched)
                        },
                        onClick = onToggleWatched,
                    )
                    if (!action.isWatched && action.hasProgress) {
                        TvRetryButton(
                            text = stringResource(Res.string.details_tv_unmark_episode_watched),
                            onClick = onClearWatched,
                        )
                    }
                    TvRetryButton(
                        text = if (action.isWatched) {
                            stringResource(Res.string.details_unmark_episodes_up_to_watched)
                        } else {
                            stringResource(Res.string.details_mark_episodes_up_to_watched)
                        },
                        onClick = onToggleWatchedUpTo,
                    )
                }
            }
        }
    }
}

@TvScreenPreview
@Composable
private fun EpisodeActionsTvDialogPreview() = ScreenPreviewTheme {
    EpisodeActionsTvDialog(
        action = EpisodesState.EpisodeAction(
            episode = "12",
            videos = persistentListOf(),
            isWatched = false,
            hasProgress = true,
            isInWatchLater = false,
        ),
        onToggleWatched = {},
        onClearWatched = {},
        onToggleWatchedUpTo = {},
        onDismiss = {},
    )
}
