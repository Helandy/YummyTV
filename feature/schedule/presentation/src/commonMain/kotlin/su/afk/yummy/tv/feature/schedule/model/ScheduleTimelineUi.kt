package su.afk.yummy.tv.feature.schedule.model

data class ScheduleTimelineUi(
    val zoneId: String = "UTC",
    val nowMillis: Long = 0L,
    val dayGroups: List<ScheduleDayUi> = emptyList(),
    val selectedEpochDay: Long? = null,
) {
    val selectedGroup: ScheduleDayUi?
        get() = dayGroups.firstOrNull { it.epochDay == selectedEpochDay }
            ?: dayGroups.firstOrNull()

    val availableEpochDays: List<Long>
        get() = dayGroups.map { it.epochDay }
}
