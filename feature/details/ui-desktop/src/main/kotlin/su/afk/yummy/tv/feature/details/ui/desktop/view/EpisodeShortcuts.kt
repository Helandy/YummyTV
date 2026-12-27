package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EpisodeShortcuts(state: DetailsState.State, onEvent: (DetailsState.Event) -> Unit) {
    val videos = (state.videosState as? VideosUiState.Content)?.videos ?: return
    val episodes = remember(videos) {
        videos.asSequence().map { it.episode }.filter { it.isNotBlank() }.distinct().take(6).toList()
    }
    if (episodes.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DesktopSectionHeader(title = stringResource(Res.string.desktop_episode_dubbings))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            episodes.forEach { episode ->
                DesktopTonalPill(
                    text = episode,
                    onClick = { onEvent(DetailsState.Event.EpisodeDubbingsSelected(episode)) },
                    height = 36.dp,
                    modifier = Modifier.testTag("detailsDubbings_$episode"),
                )
            }
        }
    }
}
