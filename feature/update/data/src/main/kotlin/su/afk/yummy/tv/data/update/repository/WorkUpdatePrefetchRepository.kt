package su.afk.yummy.tv.data.update.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.data.update.apk.PrefetchedApk
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder
import su.afk.yummy.tv.data.update.service.UpdateNetwork
import su.afk.yummy.tv.data.update.service.UpdatePrefetchWorker
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import javax.inject.Inject

internal class WorkUpdatePrefetchRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cache: PrefetchedApk,
    private val state: UpdateDownloadStateHolder,
    private val network: UpdateNetwork,
) : UpdatePrefetchRepository {
    private val work get() = WorkManager.getInstance(context)
    private val lock = Mutex()

    override suspend fun cachedRelease(): AppRelease? = withContext(Dispatchers.IO) {
        lock.withLock {
            val release = cache.release() ?: return@withLock null
            val file = cache.restore(release.apkUrl, release.version) ?: return@withLock null
            state.update(release.apkUrl, UpdateDownloadState.Downloaded(file))
            release
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        lock.withLock { select(null) }
    }

    override suspend fun prepare(release: AppRelease, automatic: Boolean): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            select(release)
            val url = release.apkUrl
            if (state.current(url) is UpdateDownloadState.Downloading) return@withLock automatic
            val file = cache.restore(url, release.version)
            if (file != null) {
                state.update(url, UpdateDownloadState.Downloaded(file))
                return@withLock false
            }
            val downloaded = state.current(url) as? UpdateDownloadState.Downloaded
            if (downloaded != null) {
                if (downloaded.file.exists()) return@withLock false
                state.update(url, UpdateDownloadState.Idle)
            }
            if (!automatic || !network.allowed()) return@withLock false
            val request = OneTimeWorkRequestBuilder<UpdatePrefetchWorker>()
                .setInputData(workDataOf("url" to url, "version" to release.version))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .build()
            work.enqueueUniqueWork(WORK, ExistingWorkPolicy.KEEP, request).result.get()
            true
        }
    }

    // Смена релиза отменяет старую задачу даже при совпадении прямой ссылки.
    private fun select(release: AppRelease?) {
        val old = cache.url
        if (cache.select(release) && old != null) {
            work.cancelUniqueWork(WORK).result.get()
            if (state.current(old) is UpdateDownloadState.Downloaded) state.update(old, UpdateDownloadState.Idle)
        }
    }

    private companion object {
        const val WORK = "prefetch-app-update"
    }
}
