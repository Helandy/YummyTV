package su.afk.yummy.tv.feature.account.ui.common.android.utils

import android.text.format.DateFormat
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private fun WatchHistoryCell.toJavaLocalDate(): LocalDate =
    LocalDate.ofEpochDay(date.epochDay)

actual fun WatchHistoryCell.dayTitle(): String = dayTitle(Locale.getDefault())

fun WatchHistoryCell.dayTitle(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)
        .format(toJavaLocalDate())

actual fun WatchHistoryCell.weekdayName(): String = weekdayName(Locale.getDefault())

fun WatchHistoryCell.weekdayName(locale: Locale = Locale.getDefault()): String =
    toJavaLocalDate().dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale)

actual fun currentLocaleWeekdayLabels(): List<String> {
    val locale = Locale.getDefault()
    return WeekFields.of(locale).firstDayOfWeek.weekdayLabels(locale)
}

fun DayOfWeek.weekdayLabels(locale: Locale = Locale.getDefault()): List<String> =
    (0 until 7).map { plus(it.toLong()).getDisplayName(TextStyle.SHORT_STANDALONE, locale) }

internal actual fun WatchHistoryCell.dayLabel(): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMM")
    return DateTimeFormatter.ofPattern(pattern, locale).format(toJavaLocalDate())
}
