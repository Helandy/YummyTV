package su.afk.yummy.tv.core.utils.formatting

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSRelativeDateTimeFormatter
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

actual fun Long.formatLocalizedDateTimeSeconds(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateStyle = NSDateFormatterShortStyle
        timeStyle = NSDateFormatterShortStyle
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this.toDouble()))
}

actual fun Long.formatLocalizedShortDateSeconds(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateStyle = NSDateFormatterShortStyle
        timeStyle = NSDateFormatterNoStyle
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this.toDouble()))
}

actual fun Long.formatLocalizedDateSeconds(): String =
    (this * 1_000L).formatLocalizedDateMillis()

actual fun Long.formatLocalizedDateMillis(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateStyle = NSDateFormatterShortStyle
        timeStyle = NSDateFormatterNoStyle
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this / 1_000.0))
}

actual fun Long.formatRelativeDateTime(nowMillis: Long): String {
    val formatter = NSRelativeDateTimeFormatter().apply {
        locale = NSLocale.currentLocale
    }
    val target = NSDate.dateWithTimeIntervalSince1970(this.toDouble())
    val reference = NSDate.dateWithTimeIntervalSince1970(nowMillis / 1_000.0)
    return formatter.localizedStringForDate(target, relativeToDate = reference)
}
