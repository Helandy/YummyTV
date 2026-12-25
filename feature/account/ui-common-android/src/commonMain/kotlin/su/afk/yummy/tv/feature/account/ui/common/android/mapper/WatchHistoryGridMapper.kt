package su.afk.yummy.tv.feature.account.ui.common.android.mapper

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.domain.account.model.UserWatchHistoryDay
import su.afk.yummy.tv.feature.account.ui.common.android.model.CalendarDate
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell

const val WATCH_HISTORY_GRID_COLUMNS = 7
const val WATCH_HISTORY_GRID_ROWS = 4

/**
 * Календарь последних 4 недель для текущей локали и часового пояса устройства.
 */
expect fun List<UserWatchHistoryDay>.toCurrentWatchHistoryGrid(): ImmutableList<WatchHistoryCell>

internal fun List<UserWatchHistoryDay>.buildWatchHistoryGrid(
    todayEpochDay: Long,
    firstDayOfWeekIso: Int,
    epochSecondsToEpochDay: (Long) -> Long,
): ImmutableList<WatchHistoryCell> {
    val byDay = groupBy { epochSecondsToEpochDay(it.dateSeconds) }
    val todayDow = epochDayToDayOfWeekIso(todayEpochDay)
    val deltaToFirst = (todayDow - firstDayOfWeekIso + 7) % 7
    val startEpochDay = todayEpochDay - deltaToFirst - (WATCH_HISTORY_GRID_ROWS - 1L) * 7L
    val days = (0 until WATCH_HISTORY_GRID_COLUMNS * WATCH_HISTORY_GRID_ROWS).map { offset ->
        val day = startEpochDay + offset
        val entries = byDay[day].orEmpty()
        Triple(
            epochDayToCalendarDate(day),
            entries.sumOf { it.durationSeconds.coerceAtLeast(0L) },
            entries.sumOf { it.episodeCount.coerceAtLeast(0) },
        )
    }
    val maxDuration = days.maxOf { it.second }.coerceAtLeast(1L)
    return days.map { (date, duration, episodes) ->
        WatchHistoryCell(
            date = date,
            durationSeconds = duration,
            episodeCount = episodes,
            intensity = if (duration <= 0L) {
                0f
            } else {
                (MIN_INTENSITY + (1f - MIN_INTENSITY) * duration.toFloat() / maxDuration).coerceIn(MIN_INTENSITY, 1f)
            },
            isToday = date.epochDay == todayEpochDay,
            isFuture = date.epochDay > todayEpochDay,
        )
    }.toImmutableList()
}

/** 1970-01-01 was Thursday (ISO 4). */
internal fun epochDayToDayOfWeekIso(epochDay: Long): Int =
    (((epochDay + 3L) % 7L + 7L) % 7L).toInt() + 1

/** Howard Hinnant's civil-from-days algorithm (Gregorian calendar). */
internal fun epochDayToCalendarDate(epochDay: Long): CalendarDate {
    val z = epochDay + 719468L
    val era = (if (z >= 0) z else z - 146096L) / 146097L
    val doe = z - era * 146097L
    val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
    val m = (mp + if (mp < 10L) 3L else -9L).toInt()
    val year = (y + if (m <= 2) 1L else 0L).toInt()
    return CalendarDate(
        year = year,
        month = m,
        dayOfMonth = d,
        dayOfWeekIso = epochDayToDayOfWeekIso(epochDay),
        epochDay = epochDay,
    )
}

private const val MIN_INTENSITY = 0.32f
