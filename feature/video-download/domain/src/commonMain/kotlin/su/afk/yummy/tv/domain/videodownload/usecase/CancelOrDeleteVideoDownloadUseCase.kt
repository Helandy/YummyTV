package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.EpisodeDownloadRepository

/** Отменяет активную загрузку либо удаляет сохранённую серию. */
class CancelOrDeleteVideoDownloadUseCase(
    private val repository: EpisodeDownloadRepository,
) {
    suspend operator fun invoke(id: Long) {
        repository.cancelOrDelete(id)
    }
}
