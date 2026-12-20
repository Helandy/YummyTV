package su.afk.yummy.tv.domain.videodownload.repository

/** Управление существующими задачами. */
interface DownloadQueueRepository {
    suspend fun pause(id: Long)
    suspend fun resume(id: Long)
    suspend fun delete(id: Long)
}
