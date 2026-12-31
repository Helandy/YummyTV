package su.afk.yummy.tv.feature.player.ui.desktop.view.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_dubbing
import su.afk.yummy.tv.core.designsystem.desktop.desktop_exit_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_local_file
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState

@Composable
internal fun PlayerOverlayTopBar(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    playback: PlaybackState,
    episodeLabel: String,
    clockText: String,
    onPickLocalFile: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                ),
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlayerGlassIconButton(
                onClick = { onEvent(PlayerState.Event.Back) },
                modifier = Modifier.testTag("playerBack"),
            ) {
                Icon(
                    imageVector = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val titleLine = buildList {
                    add(state.animeTitle.ifBlank { stringResource(Res.string.desktop_playback) })
                    if (ui.activeEpisode.isNotBlank()) add("$episodeLabel ${ui.activeEpisode}")
                }.joinToString(" · ")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                ) {
                    Text(
                        text = titleLine,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (ui.activeDubbingLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.54f),
                    ) {
                        Text(
                            text = "${stringResource(Res.string.desktop_dubbing)}: ${ui.activeDubbingLabel}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.animeId > 0) {
                PlayerGlassIconButton(onClick = { onEvent(PlayerState.Event.OpenDetails) }) {
                    Icon(
                        imageVector = DesktopIcons.Info,
                        contentDescription = stringResource(Res.string.desktop_details),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            PlayerGlassIconButton(
                onClick = onPickLocalFile,
                modifier = Modifier.testTag("localFile"),
            ) {
                Icon(
                    imageVector = DesktopIcons.Folder,
                    contentDescription = stringResource(Res.string.desktop_local_file),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                ) {
                    Text(
                        text = clockText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
                if (ui.activeBalancerLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.92f),
                    ) {
                        Text(
                            text = ui.activeBalancerLabel,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                        )
                    }
                }
            }
            PlayerGlassIconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.testTag("overlay.fullscreen"),
            ) {
                Icon(
                    imageVector = if (playback.fullscreen) {
                        Icons.Filled.FullscreenExit
                    } else {
                        Icons.Filled.Fullscreen
                    },
                    contentDescription = stringResource(
                        if (playback.fullscreen) Res.string.desktop_exit_full else Res.string.desktop_full,
                    ),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
