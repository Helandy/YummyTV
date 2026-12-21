package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState

@Composable
internal fun EpisodeShortcuts(state: DetailsState.State, onEvent: (DetailsState.Event) -> Unit) {
    val videos = (state.videosState as? VideosUiState.Content)?.videos ?: return
    val episodes = remember(videos) {
        videos.asSequence().map { it.episode }.filter { it.isNotBlank() }.distinct().take(6).toList()
    }
    if (episodes.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.desktop_episode_dubbings), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            episodes.forEach { episode ->
                OutlinedButton(
                    onClick = { onEvent(DetailsState.Event.EpisodeDubbingsSelected(episode)) },
                    modifier = Modifier.testTag("detailsDubbings_$episode"),
                ) { Text(episode) }
            }
        }
    }
}
