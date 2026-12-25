package su.afk.yummy.tv.feature.details.utils

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

actual fun Long.formatReleaseWeekdayTime(nowEpochSeconds: Long): String {
    val withinWindow = this - nowEpochSeconds < WEEKDAY_WINDOW_DAYS * SECONDS_PER_DAY
    val pattern = if (withinWindow) "EE, HH:mm" else "d MMM, HH:mm"
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = pattern
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this.toDouble()))
        .replace(".,", ",")
}

private const val WEEKDAY_WINDOW_DAYS = 7L
private const val SECONDS_PER_DAY = 86_400L
