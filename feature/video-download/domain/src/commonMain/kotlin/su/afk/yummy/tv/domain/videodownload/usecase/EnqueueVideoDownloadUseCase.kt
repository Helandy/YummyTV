package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.repository.EpisodeDownloadRepository

/** Добавляет серию в очередь офлайн-загрузки. */
class EnqueueVideoDownloadUseCase(
    private val repository: EpisodeDownloadRepository,
) {
    suspend operator fun invoke(request: VideoDownloadRequest) =
        repository.submit(request)
}
