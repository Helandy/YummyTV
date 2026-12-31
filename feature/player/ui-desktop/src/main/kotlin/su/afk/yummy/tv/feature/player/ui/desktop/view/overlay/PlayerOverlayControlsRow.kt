package su.afk.yummy.tv.feature.player.ui.desktop.view.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_next_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_prev_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_forward
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState

@Composable
internal fun PlayerOverlayControlsRow(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    playback: PlaybackState,
    posMs: Long,
    volume: Float,
    openMenu: OverlayMenu,
    onOpenMenuChange: (OverlayMenu) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSeekSeconds: (Double) -> Unit,
    onPickLocalSubtitle: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (ui.hasPrevEpisode) {
            PlayerGlassIconButton(
                onClick = { onEvent(PlayerState.Event.PrevEpisode) },
                modifier = Modifier.testTag("overlay.prevEpisode"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(Res.string.desktop_prev_episode),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (playback.durationSeconds > 0) {
            PlayerGlassIconButton(
                onClick = { onSeekSeconds((playback.positionSeconds - 10.0).coerceAtLeast(0.0)) },
            ) {
                Icon(
                    imageVector = Icons.Filled.Replay10,
                    contentDescription = stringResource(Res.string.desktop_seek_back),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            PlayerGlassIconButton(
                onClick = {
                    onSeekSeconds(
                        (playback.positionSeconds + 10.0).coerceAtMost(playback.durationSeconds),
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.Forward10,
                    contentDescription = stringResource(Res.string.desktop_seek_forward),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp),
        )
        Slider(
            value = volume,
            onValueChange = onVolumeChange,
            modifier = Modifier.width(104.dp).testTag("volume"),
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
            ),
        )

        Spacer(Modifier.weight(1f))

        PlayerOverlayOptionMenus(
            state = state,
            ui = ui,
            posMs = posMs,
            openMenu = openMenu,
            onOpenMenuChange = onOpenMenuChange,
            onPickLocalSubtitle = onPickLocalSubtitle,
            onEvent = onEvent,
        )

        if (ui.hasNextEpisode) {
            PlayerGlassIconButton(
                onClick = { onEvent(PlayerState.Event.NextEpisode()) },
                modifier = Modifier.testTag("overlay.nextEpisode"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = stringResource(Res.string.desktop_next_episode),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
