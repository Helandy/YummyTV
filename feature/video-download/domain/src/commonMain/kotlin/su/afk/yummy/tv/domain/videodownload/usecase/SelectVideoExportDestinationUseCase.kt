package su.afk.yummy.tv.domain.videodownload.usecase

import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.repository.VideoExportDestinationRepository

/** Сохраняет выбранную пользователем папку экспорта. */
class SelectVideoExportDestinationUseCase(
    private val repository: VideoExportDestinationRepository,
) {
    suspend operator fun invoke(uri: String): VideoExportDestination =
        repository.selectDestination(uri)
}
