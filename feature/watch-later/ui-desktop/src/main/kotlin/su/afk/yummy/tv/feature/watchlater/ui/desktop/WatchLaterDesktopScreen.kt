package su.afk.yummy.tv.feature.watchlater.ui.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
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
    val listState = rememberLazyListState()
    BaseDesktopScreen(
        isEmpty = state.items.isEmpty(),
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.desktop_watch_later_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("watchLaterEmpty"),
                )
            }
        },
        topBar = {
            Text(
                text = stringResource(Res.string.desktop_watch_later),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 920.dp).fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.items, key = { "${it.animeId}:${it.episode}" }) { item ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val hovered by interactionSource.collectIsHoveredAsState()
                    val borderColor by animateColorAsState(
                        targetValue = if (hovered) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = tween(140),
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth().hoverable(interactionSource),
                        shape = MaterialTheme.shapes.medium,
                        color = if (hovered) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(if (hovered) 2.dp else 0.dp, borderColor),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = item.animeTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${stringResource(Res.string.desktop_episode)} ${item.episode}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            DesktopPrimaryPill(
                                text = stringResource(Res.string.desktop_open),
                                icon = DesktopIcons.PlayFilled,
                                onClick = { onEvent(WatchLaterState.Event.ItemSelected(item.animeId, item.episode)) },
                                height = 38.dp,
                                modifier = Modifier.testTag("watchLaterOpen_${item.animeId}_${item.episode}"),
                            )
                            DesktopSquareIconButton(
                                icon = DesktopIcons.Delete,
                                contentDescription = stringResource(Res.string.community_delete),
                                onClick = { onEvent(WatchLaterState.Event.RemoveSelected(item.animeId, item.episode)) },
                                size = 38.dp,
                                modifier = Modifier.testTag("watchLaterRemove_${item.animeId}_${item.episode}"),
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
