package su.afk.yummy.tv.domain.videodownload.repository

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination

interface VideoExportDestinationRepository {
    fun observeDestination(): Flow<VideoExportDestination?>
    suspend fun selectDestination(uri: String): VideoExportDestination
}
