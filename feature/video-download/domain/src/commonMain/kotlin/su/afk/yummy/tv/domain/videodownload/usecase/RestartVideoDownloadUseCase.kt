package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

/** Перезапускает загрузку, при необходимости используя обновлённый поток. */
class RestartVideoDownloadUseCase(private val repository: VideoDownloadRepository) {
    suspend operator fun invoke(
        id: Long,
        stream: VideoDownloadRestartStream? = null,
    ) {
        repository.restart(id, stream)
    }
}
