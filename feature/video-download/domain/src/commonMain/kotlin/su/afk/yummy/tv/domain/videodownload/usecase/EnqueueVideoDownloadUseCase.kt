package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

/** Добавляет серию в очередь офлайн-загрузки. */
class EnqueueVideoDownloadUseCase(
    private val repository: VideoDownloadRepository,
) {
    suspend operator fun invoke(request: VideoDownloadRequest): VideoDownloadItem =
        repository.enqueue(request)
}
