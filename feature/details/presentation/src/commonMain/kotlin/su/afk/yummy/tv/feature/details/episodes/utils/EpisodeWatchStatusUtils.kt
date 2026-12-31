package su.afk.yummy.tv.feature.details.episodes.utils

import su.afk.yummy.tv.core.utils.formatting.millisToClockTime
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchStatus

fun EpisodeWatchStatus.durationLabel(fallbackDurationSeconds: Int?): String? {
    val fallbackMs = fallbackDurationSeconds?.takeIf { it > 0 }?.times(1_000L)
    return when (this) {
        EpisodeWatchStatus.None -> fallbackMs?.millisToClockTime()

        is EpisodeWatchStatus.Watched ->
            (durationMs.takeIf { it > 0 } ?: fallbackMs)?.millisToClockTime()

        is EpisodeWatchStatus.InProgress -> {
            val totalMs = durationMs.takeIf { it > 0 } ?: fallbackMs
                ?: return positionMs.millisToClockTime()
            "${positionMs.millisToClockTime()} / ${totalMs.millisToClockTime()}"
        }
    }
}
