package su.afk.yummy.tv.core.designsystem.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

actual class TrailerWebPlayerController actual constructor() {
    actual fun togglePlayback() = Unit
    actual fun seekBy(seconds: Int) = Unit
}

@Composable
actual fun TrailerWebPlayer(
    videoId: String?,
    embedUrl: String,
    controller: TrailerWebPlayerController,
    onError: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier = modifier.background(Color.Black))
}
