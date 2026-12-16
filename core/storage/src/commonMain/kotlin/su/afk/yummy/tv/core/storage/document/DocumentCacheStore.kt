package su.afk.yummy.tv.core.storage.document

import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.common.coroutines.KeyedMutex
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching

internal class DocumentCacheStore(private val dao: DocumentCacheDao) : DocumentCacheStorage {
    private val requestLocks = KeyedMutex<String>()
    private val versionLock = Mutex()
    private var invalidationVersion = 0L

    private suspend fun currentVersion(): Long = versionLock.withLock { invalidationVersion }
    private suspend fun bumpVersion() {
        versionLock.withLock { invalidationVersion++ }
    }

    override suspend fun <T> getOrFetch(
        cacheKey: String,
        ttlMs: Long,
        forceRefresh: Boolean,
        decode: (String) -> T,
        encode: (T) -> String,
        fetch: suspend () -> T,
    ): T = requestLocks.withLock(cacheKey) {
        val stored = dao.get(cacheKey)
        val decoded = stored?.payload?.let { payload ->
            runCatching { decode(payload) }.getOrNull()
        }
        val now = Clock.System.now().toEpochMilliseconds()
        val ageMs = stored?.let { now - it.cachedAt }
        val fresh = ageMs != null && ageMs in 0..ttlMs
        if (!forceRefresh && fresh && decoded != null) return@withLock decoded

        val versionBeforeFetch = currentVersion()
        runSuspendCatching {
            fetch().also { value ->
                if (currentVersion() == versionBeforeFetch) {
                    dao.save(
                        DocumentCacheEntry(
                            cacheKey = cacheKey,
                            payload = encode(value),
                            cachedAt = Clock.System.now().toEpochMilliseconds(),
                        ),
                    )
                }
            }
        }.getOrElse { error -> decoded ?: throw error }
    }

    override suspend fun read(cacheKey: String): String? = dao.get(cacheKey)?.payload

    override suspend fun delete(cacheKey: String) {
        bumpVersion()
        dao.delete(cacheKey)
    }

    override suspend fun deleteByPrefix(prefix: String) {
        bumpVersion()
        dao.deleteByPrefix(prefix)
    }

    override suspend fun deleteUserNamespace(namespace: String) {
        bumpVersion()
        dao.deleteUserNamespace(namespace)
    }
}
