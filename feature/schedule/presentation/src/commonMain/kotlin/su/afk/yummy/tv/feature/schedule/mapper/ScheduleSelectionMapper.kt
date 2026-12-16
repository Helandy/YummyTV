package su.afk.yummy.tv.feature.schedule.mapper

import su.afk.yummy.tv.feature.schedule.model.ScheduleTimelineUi

internal fun ScheduleTimelineUi.withSelectedDay(epochDay: Long): ScheduleTimelineUi =
    copy(selectedEpochDay = epochDay.takeIf { it in availableEpochDays } ?: selectedEpochDay)
