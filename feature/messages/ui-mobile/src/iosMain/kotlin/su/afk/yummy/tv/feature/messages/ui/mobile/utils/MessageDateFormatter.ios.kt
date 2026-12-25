package su.afk.yummy.tv.feature.messages.ui.mobile.utils

import androidx.compose.runtime.Composable
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

@Composable
internal actual fun Long.formatMessageDate(): String {
    val date = NSDate.dateWithTimeIntervalSince1970(this.toDouble())
    val timeFormatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateStyle = NSDateFormatterNoStyle
        timeStyle = NSDateFormatterShortStyle
    }
    val time = timeFormatter.stringFromDate(date)
    if (NSCalendar.currentCalendar.isDateInToday(date)) return time
    val dateFormatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = "dd.MM"
    }
    return "${dateFormatter.stringFromDate(date)} $time"
}
