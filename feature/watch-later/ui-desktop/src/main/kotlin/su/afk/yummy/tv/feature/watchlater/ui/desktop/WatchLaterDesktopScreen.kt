package su.afk.yummy.tv.feature.watchlater.ui.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_delete
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_open
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_empty
import su.afk.yummy.tv.feature.watchlater.WatchLaterState

@Composable
fun WatchLaterDesktopScreen(
    state: WatchLaterState.State,
    effect: Flow<WatchLaterState.Effect>,
    onEvent: (WatchLaterState.Event) -> Unit,
) {
    BaseDesktopScreen(topBar = { Text(stringResource(Res.string.desktop_watch_later), style = MaterialTheme.typography.headlineMedium) }) {
        if (state.items.isEmpty()) {
            Text(stringResource(Res.string.desktop_watch_later_empty), modifier = Modifier.testTag("watchLaterEmpty"))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.items, key = { "${it.animeId}:${it.episode}" }) { item ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(item.animeTitle, style = MaterialTheme.typography.titleMedium)
                                Text("${stringResource(Res.string.desktop_episode)} ${item.episode}")
                            }
                            Button(
                                onClick = { onEvent(WatchLaterState.Event.ItemSelected(item.animeId, item.episode)) },
                                modifier = Modifier.testTag("watchLaterOpen_${item.animeId}_${item.episode}"),
                            ) { Text(stringResource(Res.string.desktop_open)) }
                            OutlinedButton(
                                onClick = { onEvent(WatchLaterState.Event.RemoveSelected(item.animeId, item.episode)) },
                                modifier = Modifier.testTag("watchLaterRemove_${item.animeId}_${item.episode}"),
                            ) { Text(stringResource(Res.string.community_delete)) }
                        }
                    }
                }
            }
        }
    }
}
