package su.afk.yummy.tv.data.schedule.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.schedule.utils.isScheduleFresh
import kotlin.time.Duration

/** Одна политика чтения и обновления для Room и кеша в памяти. */
internal class ScheduleCacheRepository {
    private val lock = Mutex()

    suspend fun <Cache : Any, Result> load(
        read: suspend () -> Cache?,
        age: (Cache) -> Duration,
        fetch: suspend () -> Cache,
        store: suspend (Cache) -> Unit,
        decode: (Cache) -> Result,
    ): Result = lock.withLock {
        offlineFirstCache(
            read = read,
            isFresh = { isScheduleFresh(age(it)) },
            toDomain = decode,
            fetchAndSave = { fetch().also { store(it) } },
        )
    }
}
