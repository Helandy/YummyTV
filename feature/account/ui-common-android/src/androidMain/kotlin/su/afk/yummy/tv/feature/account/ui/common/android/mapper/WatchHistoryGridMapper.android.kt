package su.afk.yummy.tv.feature.account.ui.common.android.mapper

import kotlinx.collections.immutable.ImmutableList
import su.afk.yummy.tv.domain.account.model.UserWatchHistoryDay
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

actual fun List<UserWatchHistoryDay>.toCurrentWatchHistoryGrid(): ImmutableList<WatchHistoryCell> {
    val zone = ZoneId.systemDefault()
    val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    return toWatchHistoryGrid(
        today = LocalDate.now(zone),
        zone = zone,
        firstDayOfWeek = firstDayOfWeek,
    )
}

fun List<UserWatchHistoryDay>.toWatchHistoryGrid(
    today: LocalDate,
    zone: ZoneId,
    firstDayOfWeek: DayOfWeek,
): ImmutableList<WatchHistoryCell> = buildWatchHistoryGrid(
    todayEpochDay = today.toEpochDay(),
    firstDayOfWeekIso = firstDayOfWeek.value,
    epochSecondsToEpochDay = { seconds ->
        Instant.ofEpochSecond(seconds).atZone(zone).toLocalDate().toEpochDay()
    },
)
