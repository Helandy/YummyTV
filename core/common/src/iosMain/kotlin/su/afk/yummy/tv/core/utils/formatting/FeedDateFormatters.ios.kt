package su.afk.yummy.tv.core.utils.formatting

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.languageCode
import platform.Foundation.timeZoneWithAbbreviation

private const val SECONDS_IN_DAY = 24L * 60L * 60L

actual fun Long.formatFeedDateTime(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = "d MMMM, HH:mm"
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this.toDouble()))
}

actual fun Long.formatAirDate(): String {
    val dayOnly = this % SECONDS_IN_DAY == 0L
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = if (dayOnly) "d MMM" else "d MMM, HH:mm"
        if (dayOnly) {
            NSTimeZone.timeZoneWithAbbreviation("UTC")?.let { timeZone = it }
        }
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this.toDouble()))
}

actual fun Long.formatCommentDateTime(): String {
    val currentLocale = NSLocale.currentLocale
    val pattern = if (currentLocale.languageCode == "ru") {
        "d MMM yyyy 'в' HH:mm"
    } else {
        "d MMM yyyy, HH:mm"
    }
    val formatter = NSDateFormatter().apply {
        locale = currentLocale
        dateFormat = pattern
    }
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(this.toDouble()))
}
