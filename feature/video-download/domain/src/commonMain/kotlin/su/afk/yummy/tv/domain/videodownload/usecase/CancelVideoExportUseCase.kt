package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository

/** Отменяет экспорт выбранной скачанной серии. */
class CancelVideoExportUseCase(
    private val repository: VideoDownloadExportRepository,
) {
    suspend operator fun invoke(id: Long) {
        repository.cancel(id)
    }
}
