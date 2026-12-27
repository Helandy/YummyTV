package su.afk.yummy.tv.feature.schedule.ui.desktop.utils

import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

internal fun formatClockTime(epochSeconds: Long): String =
    Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).format(clockFormat)

internal fun AnimeScheduleItem.subtitle(): String {
    val episodes = airedEpisodes?.let { aired -> totalEpisodes?.let { "$aired / $it" } }
    return episodes.orEmpty()
}
