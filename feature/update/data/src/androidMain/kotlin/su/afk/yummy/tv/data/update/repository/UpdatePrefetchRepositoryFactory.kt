package su.afk.yummy.tv.data.update.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import su.afk.yummy.tv.data.update.apk.PrefetchedApk
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder
import su.afk.yummy.tv.data.update.service.UpdateNetwork
import su.afk.yummy.tv.data.update.service.UpdatePrefetchWorker

internal fun createUpdatePrefetchRepository(
    context: Context,
    cache: PrefetchedApk,
    state: UpdateDownloadStateHolder,
    network: UpdateNetwork,
): WorkUpdatePrefetchRepository = WorkUpdatePrefetchRepository(
    state = state,
    currentUrl = { cache.url },
    cached = cache::release,
    restore = { url, version -> cache.restore(url, version)?.absolutePath },
    selectRelease = cache::select,
    exists = { java.io.File(it).exists() },
    allowed = network::allowed,
    enqueue = { release ->
        val work = WorkManager.getInstance(context)
        val url = release.apkUrl
        val request = OneTimeWorkRequestBuilder<UpdatePrefetchWorker>()
            .setInputData(workDataOf("url" to url, "version" to release.version))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .build()
        work.enqueueUniqueWork(WORK, ExistingWorkPolicy.KEEP, request).result.get()
    },
    cancel = { WorkManager.getInstance(context).cancelUniqueWork(WORK).result.get() },
    isFailed = cache::isFailed,
)

private const val WORK = "prefetch-app-update"
