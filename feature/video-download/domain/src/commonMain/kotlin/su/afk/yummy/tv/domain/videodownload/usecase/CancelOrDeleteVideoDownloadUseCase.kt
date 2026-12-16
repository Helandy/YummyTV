package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

/** Отменяет активную загрузку либо удаляет сохранённую серию. */
class CancelOrDeleteVideoDownloadUseCase(
    private val repository: VideoDownloadRepository,
) {
    suspend operator fun invoke(id: Long) {
        repository.cancelOrDelete(id)
    }
}
