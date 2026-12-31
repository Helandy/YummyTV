package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.common.VideoSize

/** Размер на выходе декодера может быть ниже выбранного потолка ABR. */
@Composable
fun rememberRenderedQuality(
    player: Player,
    master: String?,
    selected: String?,
): String? {
    if (master == null) return selected
    var height by remember(player, master) { mutableStateOf(player.videoSize.height) }
    DisposableEffect(player, master) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                height = videoSize.height
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return height.takeIf { it > 0 }?.let { "${it}p" }
}
