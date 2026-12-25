package su.afk.yummy.tv.feature.videodownload

import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository

/** Адаптирует команды менеджера загрузок платформы к общей очереди. */
class DownloadQueueActions(
    private val onPause: suspend (Long) -> Unit,
    private val onResume: suspend (Long) -> Unit,
    private val onDelete: suspend (Long) -> Unit,
) : DownloadQueueRepository {
    override suspend fun pause(id: Long) = onPause(id)
    override suspend fun resume(id: Long) = onResume(id)
    override suspend fun delete(id: Long) = onDelete(id)
}
