package su.afk.yummy.tv.feature.details.episodes.utils

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.isMeaningfulProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.model.anime.progress
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchStatus
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex

fun List<AnimeVideo>.watchStatus(
    watchProgress: DetailsWatchProgressIndex,
): EpisodeWatchStatus {
    val best = watchProgress.bestFor(this)
        ?: return EpisodeWatchStatus.None

    if (!best.isMeaningfulProgress()) {
        return EpisodeWatchStatus.None
    }

    val progress = best.progress()
    return if (best.isWatchedProgress()) {
        EpisodeWatchStatus.Watched(
            positionMs = best.positionMs,
            durationMs = best.durationMs,
        )
    } else {
        EpisodeWatchStatus.InProgress(
            progress = progress,
            positionMs = best.positionMs,
            durationMs = best.durationMs,
        )
    }
}

/** Тайминг серии: «24:00» без прогресса и у досмотренных, «11:24 / 24:00» — у начатых. */
