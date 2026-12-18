package su.afk.yummy.tv.feature.schedule.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.feature.schedule.mapper.toTimelineUi
import java.time.Instant
import java.time.ZoneId

val scheduleTimelineModule = module {
    factory {
        val appClock = get<AppClock>()
        ScheduleTimelineBuilder { days, selected, allowed ->
            val zone = ZoneId.systemDefault()
            days.toTimelineUi(
                zone = zone,
                now = Instant.ofEpochMilli(appClock.nowMillis()).atZone(zone),
                selectedEpochDay = selected,
                allowedAnimeIds = allowed,
            )
        }
    }
}
