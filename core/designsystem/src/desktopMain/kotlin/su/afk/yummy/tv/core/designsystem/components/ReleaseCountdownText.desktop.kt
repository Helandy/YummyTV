package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.runtime.Composable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
actual fun releaseDateText(nextEpisodeAtSeconds: Long?, nowEpochSeconds: Long): String? {
    val at = nextEpisodeAtSeconds?.takeIf { it > nowEpochSeconds } ?: return null
    return SimpleDateFormat("EEE, d MMM, HH:mm", Locale.getDefault()).format(Date(at * 1_000L))
}
