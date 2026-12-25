package su.afk.yummy.tv.feature.details.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

actual fun Long.formatReleaseWeekdayTime(nowEpochSeconds: Long): String =
    formatReleaseWeekdayTime(nowEpochSeconds, Locale.getDefault(), ZoneId.systemDefault())

fun Long.formatReleaseWeekdayTime(
    nowEpochSeconds: Long,
    locale: Locale = Locale.getDefault(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val withinWindow = this - nowEpochSeconds < WEEKDAY_WINDOW_DAYS * SECONDS_PER_DAY
    val pattern = if (withinWindow) RELEASE_WEEKDAY_TIME_PATTERN else RELEASE_DATE_TIME_PATTERN
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(Instant.ofEpochSecond(this).atZone(zone))
        .replace(".,", ",")
}

private const val WEEKDAY_WINDOW_DAYS = 7L
private const val SECONDS_PER_DAY = 86_400L
private const val RELEASE_WEEKDAY_TIME_PATTERN = "EE, HH:mm"
private const val RELEASE_DATE_TIME_PATTERN = "d MMM, HH:mm"
