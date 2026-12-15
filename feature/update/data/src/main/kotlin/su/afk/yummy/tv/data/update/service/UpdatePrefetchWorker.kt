package su.afk.yummy.tv.data.update.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.data.update.apk.PrefetchedApk
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.utils.isVersionNewer
import javax.inject.Named

@HiltWorker
class UpdatePrefetchWorker @AssistedInject internal constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val runner: UpdateDownloadRunner,
    private val network: UpdateNetwork,
    private val cache: PrefetchedApk,
    @param:Named("appVersionName") private val current: String,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = inputData.getString("url") ?: return@withContext Result.failure()
        val version = inputData.getString("version") ?: return@withContext Result.failure()
        if (cache.url != url || cache.version != version || !isVersionNewer(current, version)) {
            return@withContext Result.success()
        }
        // Процесс мог завершиться между сохранением APK и завершением задачи WorkManager.
        if (cache.restore(url, version) != null) return@withContext Result.success()
        val result = network.whileAllowed { runner.run(url, version) }
        when {
            result is UpdateDownloadState.Downloaded -> Result.success()
            runAttemptCount < 3 -> Result.retry()
            else -> Result.failure()
        }
    }
}
