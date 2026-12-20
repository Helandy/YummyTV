package su.afk.yummy.tv.domain.videodownload.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.repository.VideoExportDestinationRepository

/** Наблюдает за выбранной пользователем папкой экспорта. */
class ObserveVideoExportDestinationUseCase(
    private val repository: VideoExportDestinationRepository,
) {
    operator fun invoke(): Flow<VideoExportDestination?> = repository.observeDestination()
}
