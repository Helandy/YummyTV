package su.afk.yummy.tv.feature.schedule.di

import org.koin.dsl.module
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.secondsFromGMT
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleDay
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import su.afk.yummy.tv.feature.schedule.model.ScheduleDayUi
import su.afk.yummy.tv.feature.schedule.model.ScheduleReleaseUi
import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleNavigator

val iosSchedulePresentationModule = module {
    includes(featureScheduleCommonPresentationModule)
    factory {
        val appClock = get<AppClock>()
        ScheduleTimelineBuilder { days, selected, allowed ->
            buildIosScheduleTimeline(
                days = days,
                nowMillis = appClock.nowMillis(),
                selectedEpochDay = selected,
                allowedAnimeIds = allowed,
            )
        }
    }
    factory { ScheduleNavigator() }
    single<IScheduleNavigator> { get<ScheduleNavigator>() }
}

private fun buildIosScheduleTimeline(
    days: List<AnimeScheduleDay>,
    nowMillis: Long,
    selectedEpochDay: Long?,
    allowedAnimeIds: Set<Int>?,
): ScheduleTimelineUi {
    val tz = NSTimeZone.localTimeZone
    val offsetSeconds = tz.secondsFromGMT.toLong()
    val nowSeconds = nowMillis / 1_000L
    val todayEpochDay = floorDiv(nowSeconds + offsetSeconds, SECONDS_PER_DAY)

    val releases = days.asSequence()
        .flatMap { it.items.asSequence() }
        .filter { allowedAnimeIds == null || it.animeId in allowedAnimeIds }
        .mapNotNull { item ->
            val epochSeconds = item.nextDateEpochSeconds?.takeIf { it > 0L } ?: return@mapNotNull null
            val aired = epochSeconds <= nowSeconds
            val episode = (item.airedEpisodes ?: 0) + if (aired) 0 else 1
            ScheduleReleaseUi(
                item = item,
                epochSeconds = epochSeconds,
                episode = episode.coerceAtLeast(1),
                aired = aired,
            )
        }
        .sortedBy { it.epochSeconds }
        .toList()

    val weekdayFormatter = NSDateFormatter().apply {
        locale = NSLocale.currentLocale
        dateFormat = "ccc"
    }

    val grouped = releases.groupBy { floorDiv(it.epochSeconds + offsetSeconds, SECONDS_PER_DAY) }
    val dayGroups = grouped.entries
        .sortedBy { it.key }
        .map { (epochDay, items) ->
            val dayOfMonth = epochDayToDayOfMonth(epochDay)
            val date = NSDate.dateWithTimeIntervalSince1970(epochDay.toDouble() * SECONDS_PER_DAY + 43_200.0)
            val weekday = weekdayFormatter.stringFromDate(date)
            ScheduleDayUi(
                epochDay = epochDay,
                dayOfMonth = dayOfMonth,
                weekdayLabel = weekday,
                items = items,
                isToday = epochDay == todayEpochDay,
            )
        }

    val effectiveSelected = selectedEpochDay?.takeIf { sel -> dayGroups.any { it.epochDay == sel } }
        ?: dayGroups.firstOrNull { it.isToday }?.epochDay
        ?: dayGroups.firstOrNull()?.epochDay

    return ScheduleTimelineUi(
        zoneId = tz.name,
        nowMillis = nowMillis,
        dayGroups = dayGroups,
        selectedEpochDay = effectiveSelected,
    )
}

private fun floorDiv(
    a: Long,
    b: Long,
): Long {
    var q = a / b
    if ((a xor b) < 0L && q * b != a) q--
    return q
}

private fun epochDayToDayOfMonth(epochDay: Long): Int {
    val z = epochDay + 719468L
    val era = (if (z >= 0) z else z - 146096L) / 146097L
    val doe = z - era * 146097L
    val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    return (doy - (153L * mp + 2L) / 5L + 1L).toInt()
}

private const val SECONDS_PER_DAY = 86_400L
