package su.afk.yummy.tv.data.update.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository

internal class WorkUpdatePrefetchRepository(
    private val state: UpdateDownloadStateHolder,
    private val currentUrl: () -> String?,
    private val cached: () -> AppRelease?,
    private val restore: (String, String) -> String?,
    private val selectRelease: (AppRelease?) -> Boolean,
    private val exists: (String) -> Boolean,
    private val allowed: () -> Boolean,
    private val enqueue: (AppRelease) -> Unit,
    private val cancel: () -> Unit,
    private val isFailed: (String, String) -> Boolean = { _, _ -> false },
) : UpdatePrefetchRepository {
    private val lock = Mutex()

    override suspend fun cachedRelease(): AppRelease? = withContext(Dispatchers.IO) {
        lock.withLock {
            val release = cached() ?: return@withLock null
            val file = restore(release.apkUrl, release.version) ?: return@withLock null
            state.update(release.apkUrl, UpdateDownloadState.Downloaded(file))
            release
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        lock.withLock { select(null) }
    }

    override suspend fun prepare(
        release: AppRelease,
        automatic: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            select(release)
            val url = release.apkUrl
            if (state.current(url) is UpdateDownloadState.Downloading) return@withLock automatic
            val file = restore(url, release.version)
            if (file != null) {
                state.update(url, UpdateDownloadState.Downloaded(file))
                return@withLock false
            }
            val downloaded = state.current(url) as? UpdateDownloadState.Downloaded
            if (downloaded != null) {
                if (exists(downloaded.path)) return@withLock false
                state.update(url, UpdateDownloadState.Idle)
            }
            if (!automatic || !allowed() || isFailed(url, release.version)) return@withLock false
            enqueue(release)
            true
        }
    }

    // Смена релиза отменяет старую задачу даже при совпадении прямой ссылки.
    private fun select(release: AppRelease?) {
        val old = currentUrl()
        if (selectRelease(release) && old != null) {
            cancel()
            if (state.current(old) is UpdateDownloadState.Downloaded) state.update(old, UpdateDownloadState.Idle)
        }
    }
}
