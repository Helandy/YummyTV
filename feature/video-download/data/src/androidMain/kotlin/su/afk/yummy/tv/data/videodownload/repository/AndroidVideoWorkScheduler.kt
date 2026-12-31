package su.afk.yummy.tv.data.videodownload.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.data.videodownload.worker.VideoDownloadWorker
import su.afk.yummy.tv.data.videodownload.worker.VideoExportWorker
import java.util.concurrent.TimeUnit

internal class AndroidVideoWorkScheduler(private val context: Context) : VideoWorkScheduler {
    override fun scheduleDownload(
        id: Long,
        replace: Boolean,
        forceStreamRefresh: Boolean,
        unmetered: Boolean,
    ) {
        val networkType = if (unmetered) {
            NetworkType.UNMETERED
        } else {
            NetworkType.CONNECTED
        }
        val request = OneTimeWorkRequestBuilder<VideoDownloadWorker>()
            .setInputData(
                workDataOf(
                    VideoDownloadWorker.KEY_DOWNLOAD_ID to id,
                    VideoDownloadWorker.KEY_FORCE_STREAM_REFRESH to forceStreamRefresh,
                ),
            )
            // Без сети воркер сжёг бы все ретраи на transient-ошибках и ушёл в Failed;
            // UNMETERED (режим «только Wi-Fi») держит загрузку в очереди, пока нет безлимитной сети
            .setConstraints(Constraints(requiredNetworkType = networkType))
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                DOWNLOAD_RETRY_BACKOFF_MS,
                TimeUnit.MILLISECONDS,
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DefaultVideoDownloadRepository.uniqueWorkName(id),
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    override fun scheduleExport(
        id: Long,
        uri: String,
    ) {
        val request = OneTimeWorkRequestBuilder<VideoExportWorker>()
            .setInputData(
                workDataOf(
                    VideoExportWorker.KEY_DOWNLOAD_ID to id,
                    VideoExportWorker.KEY_DESTINATION_URI to uri,
                ),
            )
            .addTag(DefaultVideoDownloadExportRepository.workTag(id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DefaultVideoDownloadExportRepository.uniqueWorkName(id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override suspend fun cancel(name: String) {
        WorkManager.getInstance(context).cancelUniqueWork(name).await()
    }

    override suspend fun isActive(name: String): Boolean =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(name).first().any { !it.state.isFinished }

    private companion object {
        const val DOWNLOAD_RETRY_BACKOFF_MS = 10_000L
    }
}
