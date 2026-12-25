package su.afk.yummy.tv.core.designsystem.video

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

expect class TrailerWebPlayerController() {
    fun togglePlayback()
    fun seekBy(seconds: Int)
}

@Composable
expect fun TrailerWebPlayer(
    videoId: String?,
    embedUrl: String,
    controller: TrailerWebPlayerController,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
)
