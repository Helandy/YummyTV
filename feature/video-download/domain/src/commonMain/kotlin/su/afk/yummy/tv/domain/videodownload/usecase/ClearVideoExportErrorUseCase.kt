package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository

/** Сбрасывает ошибку экспорта MP4 для скачанной серии, не удаляя сам локальный файл. */
class ClearVideoExportErrorUseCase(
    private val repository: VideoDownloadExportRepository,
) {
    suspend operator fun invoke(downloadId: Long) {
        repository.updateState(
            downloadId = downloadId,
            status = VideoExportStatus.Idle,
            progress = 0f,
            errorMessage = null,
        )
    }
}
