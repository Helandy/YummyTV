package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

/**
 * Возобновляет все загрузки, поставленные на паузу, возвращая их в очередь. Запуск идёт в общем
 * порядке очереди с её лимитом параллельных загрузок и сетевой политикой.
 */
class ResumeAllVideoDownloadsUseCase(
    private val repository: VideoDownloadRepository,
) {
    suspend operator fun invoke() {
        repository.resumeAll()
    }
}
