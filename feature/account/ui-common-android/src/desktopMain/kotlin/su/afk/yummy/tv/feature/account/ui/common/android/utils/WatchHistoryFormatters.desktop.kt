package su.afk.yummy.tv.feature.account.ui.common.android.utils

import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private fun WatchHistoryCell.toJavaLocalDate(): LocalDate =
    LocalDate.ofEpochDay(date.epochDay)

actual fun WatchHistoryCell.dayTitle(): String =
    DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()).format(toJavaLocalDate())

actual fun WatchHistoryCell.weekdayName(): String =
    toJavaLocalDate().dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())

actual fun currentLocaleWeekdayLabels(): List<String> {
    val locale = Locale.getDefault()
    val first = WeekFields.of(locale).firstDayOfWeek
    return (0 until 7).map { first.plus(it.toLong()).getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
}

internal actual fun WatchHistoryCell.dayLabel(): String =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()).format(toJavaLocalDate())
