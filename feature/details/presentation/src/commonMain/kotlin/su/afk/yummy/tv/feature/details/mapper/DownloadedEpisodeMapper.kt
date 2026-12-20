package su.afk.yummy.tv.feature.details.mapper

import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.feature.details.model.DownloadedEpisodeAction
import su.afk.yummy.tv.core.model.anime.AnimeVideo

fun List<DownloadTask>.completedEpisodes(
    animeId: Int,
    videos: List<AnimeVideo>,
): Map<Pair<String, String>, DownloadedEpisodeAction<String>> {
    val groups = videos.groupBy { it.episode.episodeGroupKey() }
    return filter { it.animeId == animeId && it.status == DownloadStatus.Done }.associate { task ->
        val key = task.episode.episodeGroupKey()
        val group = groups[key].orEmpty()
        (key to task.dubbing) to DownloadedEpisodeAction(
            downloadId = task.id,
            episode = task.episode,
            downloadedDubbing = task.dubbing,
            playerName = "",
            qualityLabel = task.maxHeight?.let { "${it}p" }.orEmpty(),
            bytesDownloaded = task.bytes,
            videos = group.toImmutableList(),
            hasAlternativeDubbings = group.any { it.dubbing != task.dubbing },
        )
    }
}
