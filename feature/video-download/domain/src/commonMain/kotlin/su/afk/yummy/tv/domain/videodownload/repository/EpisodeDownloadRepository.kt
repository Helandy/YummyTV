package su.afk.yummy.tv.domain.videodownload.repository

import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest

/** Commands required by the episode picker, independent of the transfer engine. */
interface EpisodeDownloadRepository {
    suspend fun submit(request: VideoDownloadRequest)
    suspend fun cancelOrDelete(id: Long)
    suspend fun clearError(id: Long)
}
