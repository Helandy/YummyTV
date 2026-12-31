package su.afk.yummy.tv.feature.player.ui.desktop.view.overlay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_pause
import su.afk.yummy.tv.core.designsystem.desktop.desktop_resume
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.ui.desktop.utils.formatPlaybackTime

@Composable
internal fun PlayerOverlayTimelineRow(
    playback: PlaybackState,
    onTogglePause: () -> Unit,
    onSeekSeconds: (Double) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier
                .size(width = 56.dp, height = 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag("togglePause")
                .clickable(onClick = onTogglePause),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (playback.playing) Res.string.desktop_pause else Res.string.desktop_resume,
                    ),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Text(
            text = formatPlaybackTime(playback.positionSeconds),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
        )

        if (playback.durationSeconds > 0) {
            Slider(
                value = (playback.positionSeconds / playback.durationSeconds)
                    .toFloat()
                    .coerceIn(0f, 1f),
                onValueChange = { onSeekSeconds(it * playback.durationSeconds) },
                modifier = Modifier.weight(1f).testTag("seek"),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }

        Text(
            text = formatPlaybackTime(playback.durationSeconds),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
        )
    }
}
