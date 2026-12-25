package su.afk.yummy.tv.feature.account.ui.common.android.utils

import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell

private fun WatchHistoryCell.toNsDate(): NSDate =
    NSDate.dateWithTimeIntervalSince1970(date.epochDay.toDouble() * 86_400.0 + 43_200.0)

actual fun WatchHistoryCell.dayTitle(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        setLocalizedDateFormatFromTemplate("dMMM")
    }
    return formatter.stringFromDate(toNsDate())
}

actual fun WatchHistoryCell.weekdayName(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = "cccc"
    }
    return formatter.stringFromDate(toNsDate())
}

actual fun currentLocaleWeekdayLabels(): List<String> {
    val calendar = NSCalendar.currentCalendar
    val symbols = calendar.shortStandaloneWeekdaySymbols.map { it.toString() }
    if (symbols.size != 7) return listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    val startIndex = (calendar.firstWeekday.toInt() - 1).coerceIn(0, 6)
    return (0 until 7).map { symbols[(startIndex + it) % 7] }
}

internal actual fun WatchHistoryCell.dayLabel(): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        setLocalizedDateFormatFromTemplate("EEEdMMM")
    }
    return formatter.stringFromDate(toNsDate())
}
