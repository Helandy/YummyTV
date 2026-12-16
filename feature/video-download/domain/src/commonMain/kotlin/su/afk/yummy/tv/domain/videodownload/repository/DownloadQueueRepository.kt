package su.afk.yummy.tv.domain.videodownload.repository

/** Управление существующими задачами. У Android ключ Room, у Desktop строковый UUID. */
interface DownloadQueueRepository<Id : Any> {
    suspend fun pause(id: Id)
    suspend fun resume(id: Id)
    suspend fun delete(id: Id)
}
