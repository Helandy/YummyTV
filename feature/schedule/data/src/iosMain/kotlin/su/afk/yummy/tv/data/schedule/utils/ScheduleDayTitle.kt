package su.afk.yummy.tv.data.schedule.utils

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

internal actual fun scheduleDayTitle(seconds: Long): String = NSDateFormatter().apply {
    locale = NSLocale.currentLocale
    dateFormat = "cccc"
}.stringFromDate(NSDate.dateWithTimeIntervalSince1970(seconds.toDouble()))
