package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository

/** Проверяет, лежит ли ранее экспортированный файл в папке экспорта. */
class CheckExportedFileExistsUseCase(
    private val repository: VideoDownloadExportRepository,
) {
    suspend operator fun invoke(uri: String?): Boolean =
        repository.exportedFileExists(uri.orEmpty())
}
