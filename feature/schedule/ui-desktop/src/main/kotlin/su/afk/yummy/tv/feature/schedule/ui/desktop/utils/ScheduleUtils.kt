package su.afk.yummy.tv.feature.schedule.ui.desktop.utils

import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

internal fun AnimeScheduleItem.subtitle(): String {
    val time = nextDateEpochSeconds?.let {
        Instant.ofEpochSecond(it).atZone(ZoneId.systemDefault()).format(timeFormat)
    }
    val episodes = airedEpisodes?.let { aired -> totalEpisodes?.let { "$aired / $it" } }
    return listOfNotNull(time, episodes).joinToString("   ·   ")
}
