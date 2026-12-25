package su.afk.yummy.tv.core.model.seasonal

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSince1970

private const val HALLOWEEN_FROM_DAY = 20L
private const val HALLOWEEN_TO_DAY = 2L
private const val NEW_YEAR_FROM_DAY = 15L
private const val NEW_YEAR_TO_DAY = 20L

private const val MONTH_JANUARY = 1L
private const val MONTH_OCTOBER = 10L
private const val MONTH_NOVEMBER = 11L
private const val MONTH_DECEMBER = 12L

actual fun seasonalThemeAt(nowMillis: Long): SeasonalTheme {
    val date = NSDate.dateWithTimeIntervalSince1970(nowMillis / 1000.0)
    val components = NSCalendar.currentCalendar.components(
        NSCalendarUnitMonth or NSCalendarUnitDay,
        fromDate = date,
    )
    val month = components.month
    val day = components.day
    return when {
        month == MONTH_OCTOBER && day >= HALLOWEEN_FROM_DAY -> SeasonalTheme.HALLOWEEN
        month == MONTH_NOVEMBER && day <= HALLOWEEN_TO_DAY -> SeasonalTheme.HALLOWEEN
        month == MONTH_DECEMBER && day >= NEW_YEAR_FROM_DAY -> SeasonalTheme.NEW_YEAR
        month == MONTH_JANUARY && day <= NEW_YEAR_TO_DAY -> SeasonalTheme.NEW_YEAR
        else -> SeasonalTheme.NONE
    }
}

actual fun seasonalAnnouncementKey(nowMillis: Long): String {
    val theme = seasonalThemeAt(nowMillis)
    if (theme == SeasonalTheme.NONE) return ""
    val date = NSDate.dateWithTimeIntervalSince1970(nowMillis / 1000.0)
    val components = NSCalendar.currentCalendar.components(
        NSCalendarUnitYear or NSCalendarUnitMonth,
        fromDate = date,
    )
    val year = components.year
    val startYear = if (components.month == MONTH_JANUARY) year - 1L else year
    return "${theme.name}-$startYear"
}
