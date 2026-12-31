package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.runtime.Composable
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

@Composable
actual fun releaseDateText(
    nextEpisodeAtSeconds: Long?,
    nowEpochSeconds: Long,
): String? {
    val at = nextEpisodeAtSeconds?.takeIf { it > nowEpochSeconds } ?: return null
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = "EEE, d MMM, HH:mm"
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(at.toDouble()))
}
