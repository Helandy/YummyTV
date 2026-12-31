package su.afk.yummy.tv.feature.home.ui.desktop.utils

internal fun formatContinueTime(
    positionMs: Long,
    durationMs: Long,
): String {
    val pos = millisToClock(positionMs)
    return if (durationMs > 0L) "$pos / ${millisToClock(durationMs)}" else pos
}

private fun millisToClock(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
