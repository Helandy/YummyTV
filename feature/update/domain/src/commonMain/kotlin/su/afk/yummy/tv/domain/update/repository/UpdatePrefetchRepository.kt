package su.afk.yummy.tv.domain.update.repository

import su.afk.yummy.tv.domain.update.model.AppRelease

interface UpdatePrefetchRepository {
    /** Восстанавливает уже скачанный релиз, если сервер недоступен. */
    suspend fun cachedRelease(): AppRelease?

    /** Подготавливает APK и возвращает true, когда предложение нужно отложить до следующего запуска. */
    suspend fun prepare(
        release: AppRelease,
        automatic: Boolean,
    ): Boolean

    /** Отменяет устаревшую задачу и удаляет её APK. */
    suspend fun clear()
}
