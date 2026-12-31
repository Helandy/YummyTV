package su.afk.yummy.tv.feature.schedule.ui.mobile.utils

import su.afk.yummy.tv.feature.schedule.model.ScheduleRemainingLabels

internal expect fun formatScheduleTime(
    epochSeconds: Long,
    zoneId: String,
): String

internal fun formatScheduleRemaining(
    epochSeconds: Long,
    nowMillis: Long,
    labels: ScheduleRemainingLabels,
): String {
    val totalSeconds = (epochSeconds - nowMillis / 1000L).coerceAtLeast(0L)
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    return when {
        days > 0 -> listOfNotNull(
            days.toInt().ruUnit(labels.dayOne, labels.dayFew, labels.dayMany),
            hours.takeIf { it > 0 }?.toInt()?.ruUnit(labels.hourOne, labels.hourFew, labels.hourMany),
        ).joinToString(" ")
        hours > 0 -> listOfNotNull(
            hours.toInt().ruUnit(labels.hourOne, labels.hourFew, labels.hourMany),
            minutes.takeIf { it > 0 }?.toInt()?.ruUnit(labels.minuteOne, labels.minuteFew, labels.minuteMany),
        ).joinToString(" ")
        minutes > 0 -> minutes.toInt().ruUnit(labels.minuteOne, labels.minuteFew, labels.minuteMany)
        else -> labels.lessThanMinute
    }
}

private fun Int.ruUnit(
    one: String,
    few: String,
    many: String,
): String {
    val mod100 = this % 100
    val mod10 = this % 10
    val unit = when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
    return "$this $unit"
}
