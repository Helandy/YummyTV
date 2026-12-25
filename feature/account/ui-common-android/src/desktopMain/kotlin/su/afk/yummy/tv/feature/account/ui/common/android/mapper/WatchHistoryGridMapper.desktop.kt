package su.afk.yummy.tv.feature.account.ui.common.android.mapper

import kotlinx.collections.immutable.ImmutableList
import su.afk.yummy.tv.domain.account.model.UserWatchHistoryDay
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

actual fun List<UserWatchHistoryDay>.toCurrentWatchHistoryGrid(): ImmutableList<WatchHistoryCell> {
    val zone = ZoneId.systemDefault()
    val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    return buildWatchHistoryGrid(
        todayEpochDay = LocalDate.now(zone).toEpochDay(),
        firstDayOfWeekIso = firstDayOfWeek.value,
        epochSecondsToEpochDay = { seconds ->
            Instant.ofEpochSecond(seconds).atZone(zone).toLocalDate().toEpochDay()
        },
    )
}
