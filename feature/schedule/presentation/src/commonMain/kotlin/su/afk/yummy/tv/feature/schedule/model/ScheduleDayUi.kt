package su.afk.yummy.tv.feature.schedule.model

data class ScheduleDayUi(
    val epochDay: Long,
    val dayOfMonth: Int,
    val weekdayLabel: String,
    val items: List<ScheduleReleaseUi>,
    val isToday: Boolean = false,
)
