package su.afk.yummy.tv.feature.videodownload

import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository

/** Адаптирует команды менеджера загрузок платформы к общей очереди. */
class DownloadQueueActions<Id : Any>(
    private val onPause: suspend (Id) -> Unit,
    private val onResume: suspend (Id) -> Unit,
    private val onDelete: suspend (Id) -> Unit,
) : DownloadQueueRepository<Id> {
    override suspend fun pause(id: Id) = onPause(id)
    override suspend fun resume(id: Id) = onResume(id)
    override suspend fun delete(id: Id) = onDelete(id)
}
