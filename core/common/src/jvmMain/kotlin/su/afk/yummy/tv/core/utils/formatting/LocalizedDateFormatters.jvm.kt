package su.afk.yummy.tv.core.utils.formatting

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

actual fun Long.formatLocalizedDateTimeSeconds(): String = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    .withLocale(Locale.getDefault())
    .format(Instant.ofEpochSecond(this).atZone(ZoneId.systemDefault()))

actual fun Long.formatLocalizedShortDateSeconds(): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    .withLocale(Locale.getDefault())
    .format(Instant.ofEpochSecond(this).atZone(ZoneId.systemDefault()))

actual fun Long.formatLocalizedDateSeconds(): String = (this * 1_000L).formatLocalizedDateMillis()

actual fun Long.formatLocalizedDateMillis(): String {
    val locale = Locale.getDefault()
    val pattern = if (locale.language == "ru" || locale.language == "uk") "dd.MM.yyyy" else "MM/dd/yyyy"
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()))
}

actual fun Long.formatRelativeDateTime(nowMillis: Long): String {
    val diffSec = ((nowMillis - this * 1_000L) / 1_000L).coerceAtLeast(0L)
    val isRu = Locale.getDefault().language == "ru"
    return when {
        diffSec < 60L -> if (isRu) "только что" else "just now"
        diffSec < 3_600L -> {
            val mins = diffSec / 60L
            if (isRu) "$mins мин. назад" else "$mins min ago"
        }
        diffSec < 86_400L -> {
            val hours = diffSec / 3_600L
            if (isRu) "$hours ч. назад" else "$hours hr ago"
        }
        diffSec < 7L * 86_400L -> {
            val days = diffSec / 86_400L
            if (isRu) "$days дн. назад" else "$days days ago"
        }
        else -> formatLocalizedDateSeconds()
    }
}
