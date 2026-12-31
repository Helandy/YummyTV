package su.afk.yummy.tv.feature.details.ui.desktop.episodes.dubbings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.designsystem.desktop.dubbing_source
import su.afk.yummy.tv.core.designsystem.desktop.dubbing_stats
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsState

@Composable
fun EpisodeDubbingsDesktopScreen(
    state: EpisodeDubbingsState.State,
    effect: Flow<EpisodeDubbingsState.Effect>,
    onEvent: (EpisodeDubbingsState.Event) -> Unit,
) {
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && state.error == null && state.dubbings.isEmpty(),
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(EpisodeDubbingsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.desktop_empty)) },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = {
                    onEvent(EpisodeDubbingsState.Event.BackSelected)
                }, modifier = Modifier.testTag("dubbingsBack")) {
                    androidx.compose.material3.Icon(DesktopIcons.Back, contentDescription = null)
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(
                    stringResource(Res.string.desktop_episode_dubbings) + " · " + state.episode,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.dubbings, key = { it.name }) { dubbing ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(dubbing.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(
                                Res.string.dubbing_stats,
                                dubbing.views,
                                dubbing.episodeCount,
                                dubbing.supportedBalancers,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = {
                        onEvent(EpisodeDubbingsState.Event.DubbingStarToggled(dubbing.name))
                    }, modifier = Modifier.testTag("starDubbing_${dubbing.name}")) {
                        Text(if (dubbing.isStarred) "★" else "☆")
                    }
                    OutlinedButton(onClick = {
                        onEvent(EpisodeDubbingsState.Event.DubbingSelected(dubbing.name))
                    }, modifier = Modifier.testTag("selectDubbing_${dubbing.name}")) {
                        Text(stringResource(Res.string.desktop_episode_dubbings))
                    }
                }
            }
        }
    }

    state.pendingBalancerSelection?.let { picker ->
        AlertDialog(
            onDismissRequest = { onEvent(EpisodeDubbingsState.Event.BalancerPickerDismissed) },
            title = { Text(stringResource(Res.string.dubbing_source, picker.episodeNumber)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    picker.options.forEach { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(modifier = Modifier.testTag("starSource_${option.playerName}"), onClick = {
                                onEvent(EpisodeDubbingsState.Event.BalancerStarToggled(option.playerName))
                            }) {
                                Text(if (option.isStarred) "★" else "☆")
                            }
                            Text("${option.playerName} · ${option.episodeCount}", modifier = Modifier.weight(1f))
                            Button(
                                onClick = { onEvent(EpisodeDubbingsState.Event.BalancerConfirmed(option.video)) },
                                enabled = option.isSupported,
                                modifier = Modifier.testTag("selectSource_${option.playerName}"),
                            ) {
                                Text(stringResource(Res.string.desktop_play))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    onEvent(EpisodeDubbingsState.Event.BalancerPickerDismissed)
                }) { Text(stringResource(Res.string.desktop_back)) }
            },
        )
    }
}
