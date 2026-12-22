package su.afk.yummy.tv.feature.player.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_skip_segment
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEvent
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackUiState

@Composable
internal fun PlaybackChoices(state: PlaybackUiState, onEvent: (PlaybackEvent) -> Unit) {
    val episode = stringResource(Res.string.desktop_episode)
    ChoiceRow("episode", state.episodes, "$episode ") { onEvent(PlaybackEvent.EpisodeSelected(it)) }
    ChoiceRow("dubbing", state.dubbings) { onEvent(PlaybackEvent.DubbingSelected(it)) }
    ChoiceRow("audio", state.audioTracks) { onEvent(PlaybackEvent.AudioSelected(it)) }
    ChoiceRow("quality", state.qualities) { onEvent(PlaybackEvent.QualitySelected(it)) }
    ChoiceRow("subtitle", state.subtitles) { onEvent(PlaybackEvent.SubtitleSelected(it)) }
    if (state.skipToMs != null) {
        FilledTonalButton(
            onClick = { onEvent(PlaybackEvent.Skip) },
            modifier = Modifier.testTag("player.skip"),
        ) { Text(stringResource(Res.string.desktop_skip_segment)) }
    }
}

@Composable
private fun ChoiceRow(tag: String, labels: List<String>, prefix: String = "", select: (Int) -> Unit) {
    if (labels.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(labels) { index, label ->
            FilledTonalButton(
                onClick = { select(index) },
                modifier = Modifier.testTag("player.$tag.$index"),
            ) { Text(prefix + label) }
        }
    }
}
