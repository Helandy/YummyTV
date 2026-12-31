package su.afk.yummy.tv.feature.player.ui.desktop.view.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_search
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.feature.player.PlayerState

@Composable
internal fun PlayerOverlaySubtitlesMenu(
    state: PlayerState.State,
    posMs: Long,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onPickLocalSubtitle: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    Box {
        PlayerGlassIconButton(
            onClick = onExpand,
            modifier = Modifier.testTag("overlay.subtitle"),
        ) {
            Icon(
                imageVector = Icons.Filled.Subtitles,
                contentDescription = stringResource(Res.string.desktop_subtitle),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.desktop_subtitle)) },
                onClick = {
                    onDismiss()
                    onPickLocalSubtitle()
                },
            )
            if (state.allohaSubtitles.isNotEmpty()) {
                HorizontalDivider()
                state.allohaSubtitles.forEachIndexed { idx, track ->
                    val prefix = if (idx == state.selectedAllohaSubtitleIndex) "✓ " else ""
                    DropdownMenuItem(
                        text = { Text("$prefix${track.label}") },
                        onClick = {
                            onDismiss()
                            onEvent(PlayerState.Event.AllohaSubtitleSelected(idx, posMs))
                        },
                    )
                }
            }
            if (state.openSubtitlesAvailable && state.animeTitle.isNotBlank()) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(Res.string.desktop_opensubtitles_search))
                            if (state.openSubtitles.isLoading ||
                                state.openSubtitles.downloadingItemId != null
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    },
                    onClick = { onEvent(PlayerState.Event.OpenSubtitlesSheetOpened) },
                )
                if (state.openSubtitles.errorMessage != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(Res.string.desktop_opensubtitles_error),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {},
                        enabled = false,
                    )
                } else if (state.openSubtitles.items.isNotEmpty()) {
                    state.openSubtitles.items.take(8).forEach { item ->
                        val label = buildString {
                            append(item.label)
                            item.releaseGroup?.takeIf {
                                it.isNotBlank()
                            }?.let { append(" · ").append(it) }
                        }
                        DropdownMenuItem(
                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                onDismiss()
                                onEvent(PlayerState.Event.OpenSubtitlesTrackSelected(item, posMs))
                            },
                        )
                    }
                }
            }
        }
    }
}
