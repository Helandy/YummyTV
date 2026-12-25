package su.afk.yummy.tv.feature.schedule.ui.mobile.utils

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneWithName

internal actual fun formatScheduleTime(epochSeconds: Long, zoneId: String): String =
    NSDateFormatter().apply {
        dateFormat = "HH:mm"
        NSTimeZone.timeZoneWithName(zoneId)?.let { timeZone = it }
    }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochSeconds.toDouble()))
