package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.EpisodeDownloadRepository

/** Очищает текст ошибки у неудавшейся загрузки, сохраняя саму запись для возможного перезапуска. */
class ClearVideoDownloadErrorUseCase(
    private val repository: EpisodeDownloadRepository,
) {
    suspend operator fun invoke(downloadId: Long) {
        repository.clearError(downloadId)
    }
}
