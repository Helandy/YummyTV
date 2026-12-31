package su.afk.yummy.tv.domain.videodownload.usecase

import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.domain.videodownload.model.DownloadQueueEntry
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.model.DownloadedEpisode
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.queueStatus
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

/**
 * Ищет полностью скачанную серию тайтла с той же озвучкой. Номера серий сравниваются по
 * [episodeGroupKey] («1» и «01» — одна серия). Возвращает null, если подходящей загрузки нет.
 */
class FindDownloadedEpisodeUseCase private constructor(
    private val entries: suspend () -> List<DownloadQueueEntry>,
    private val desktop: DesktopDownloadRepository?,
) {
    constructor(repository: VideoDownloadRepository) : this({ repository.observeDownloads().first() }, null)
    constructor(queue: DesktopDownloadRepository) : this({ queue.tasks.value }, queue)

    suspend operator fun invoke(
        animeId: Int,
        episode: String,
        dubbing: String,
    ): DownloadedEpisode? {
        if (animeId <= 0) return null
        val episodeKey = episode.episodeGroupKey()
        return entries().firstNotNullOfOrNull { item ->
            val matchesEpisode = item.animeId == animeId &&
                item.queueStatus == VideoDownloadStatus.Downloaded &&
                item.episode.episodeGroupKey() == episodeKey
            if (!matchesEpisode || !item.dubbing.equals(dubbing, ignoreCase = true)) {
                return@firstNotNullOfOrNull null
            }
            when (item) {
                is VideoDownloadItem -> DownloadedEpisode(animeId, item.episode, item.dubbing, id = item.id)
                is DownloadTask -> desktop?.open(item.id)?.let { uri ->
                    DownloadedEpisode(animeId, item.episode, item.dubbing, localUri = uri)
                }
            }
        }
    }
}
