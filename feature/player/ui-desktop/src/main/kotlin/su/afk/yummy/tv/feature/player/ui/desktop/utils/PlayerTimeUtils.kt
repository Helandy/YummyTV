package su.afk.yummy.tv.feature.player.ui.desktop.utils

internal fun formatPlaybackTime(seconds: Double): String {
    if (!seconds.isFinite() || seconds <= 0.0) return "0:00"
    val totalSeconds = seconds.toLong()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%d:%02d".format(minutes, secs)
    }
}
