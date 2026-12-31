package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.runtime.Composable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
actual fun releaseDateText(
    nextEpisodeAtSeconds: Long?,
    nowEpochSeconds: Long,
): String? {
    val at = nextEpisodeAtSeconds?.takeIf { it > nowEpochSeconds } ?: return null
    return DateTimeFormatter.ofPattern("EEE, d MMM, HH:mm", Locale.getDefault())
        .format(Instant.ofEpochSecond(at).atZone(ZoneId.systemDefault()))
}
