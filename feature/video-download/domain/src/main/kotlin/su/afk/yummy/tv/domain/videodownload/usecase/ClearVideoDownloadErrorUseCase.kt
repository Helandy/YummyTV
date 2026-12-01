package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import javax.inject.Inject

/** Очищает текст ошибки у неудавшейся загрузки, сохраняя саму запись для возможного перезапуска. */
class ClearVideoDownloadErrorUseCase @Inject constructor(
    private val repository: VideoDownloadRepository,
) {
    suspend operator fun invoke(downloadId: Long) {
        repository.updateStatus(
            id = downloadId,
            status = VideoDownloadStatus.Failed,
            errorMessage = null,
        )
    }
}
