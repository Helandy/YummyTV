package su.afk.yummy.tv.data.schedule.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

internal actual fun scheduleDayTitle(seconds: Long): String =
    Instant.ofEpochSecond(seconds).atZone(ZoneId.systemDefault()).dayOfWeek
        .getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())
