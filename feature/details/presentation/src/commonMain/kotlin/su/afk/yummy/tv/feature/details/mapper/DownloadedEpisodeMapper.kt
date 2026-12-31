package su.afk.yummy.tv.feature.details.mapper

import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadDubbingName
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadStatusKey

internal fun List<DownloadTask>.episodeStatuses(
    animeId: Int,
    videos: List<AnimeVideo>,
): Map<String, EpisodesState.EpisodeDownloadUiState> = buildMap {
    val groups = videos.groupBy { it.episode.episodeGroupKey() }
    for (task in this@episodeStatuses) {
        if (task.animeId != animeId) continue
        val status = when (task.status) {
            DownloadStatus.Done -> EpisodesState.EpisodeDownloadUiStatus.Downloaded
            DownloadStatus.Running -> EpisodesState.EpisodeDownloadUiStatus.Downloading
            DownloadStatus.Paused -> EpisodesState.EpisodeDownloadUiStatus.Paused
            DownloadStatus.Queued -> EpisodesState.EpisodeDownloadUiStatus.Queued
            else -> EpisodesState.EpisodeDownloadUiStatus.Failed
        }
        val group = groups[task.episode.episodeGroupKey()].orEmpty()
        for (video in group) {
            val matchesTask = (task.videoId == null || video.id == task.videoId) && task.dubbing == video.dubbing
            val key = video.toDownloadStatusKey()
            if (matchesTask && key !in this) {
                put(
                    key,
                    EpisodesState.EpisodeDownloadUiState(
                        downloadId = task.id,
                        dubbing = video.toDownloadDubbingName(),
                        playerName = task.playerName.ifBlank { video.player },
                        qualityLabel = task.maxHeight?.let { "${it}p" }.orEmpty(),
                        bytesDownloaded = task.bytes,
                        status = status,
                        progress = task.total?.takeIf { it > 0 }?.let { task.bytes.toFloat() / it } ?: 0f,
                        errorMessage = null,
                    ),
                )
            }
        }
    }
}
