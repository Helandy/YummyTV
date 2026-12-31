package su.afk.yummy.tv.feature.account.ui.common.android.mapper

import kotlinx.collections.immutable.ImmutableList
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.secondsFromGMT
import platform.Foundation.timeIntervalSince1970
import su.afk.yummy.tv.domain.account.model.UserWatchHistoryDay
import su.afk.yummy.tv.feature.account.ui.common.android.model.WatchHistoryCell

actual fun List<UserWatchHistoryDay>.toCurrentWatchHistoryGrid(): ImmutableList<WatchHistoryCell> {
    val offsetSeconds = NSTimeZone.localTimeZone.secondsFromGMT.toLong()
    val nowSeconds = NSDate().timeIntervalSince1970.toLong()
    val todayEpochDay = floorDiv(nowSeconds + offsetSeconds, SECONDS_PER_DAY)
    // NSCalendar.firstWeekday: 1 = Sunday .. 7 = Saturday -> ISO: 1 = Monday .. 7 = Sunday
    val nsFirstWeekday = NSCalendar.currentCalendar.firstWeekday.toInt()
    val firstDayOfWeekIso = if (nsFirstWeekday == 1) 7 else (nsFirstWeekday - 1).coerceIn(1, 7)
    return buildWatchHistoryGrid(
        todayEpochDay = todayEpochDay,
        firstDayOfWeekIso = firstDayOfWeekIso,
        epochSecondsToEpochDay = { seconds -> floorDiv(seconds + offsetSeconds, SECONDS_PER_DAY) },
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

private const val SECONDS_PER_DAY = 86_400L
