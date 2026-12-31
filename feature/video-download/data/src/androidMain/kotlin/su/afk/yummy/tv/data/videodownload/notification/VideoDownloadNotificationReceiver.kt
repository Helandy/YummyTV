package su.afk.yummy.tv.data.videodownload.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.domain.videodownload.usecase.PauseVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.RestartVideoDownloadUseCase

class VideoDownloadNotificationReceiver : BroadcastReceiver() {
    val pauseVideoDownload: PauseVideoDownloadUseCase by lazy { org.koin.core.context.GlobalContext.get().get() }

    val restartVideoDownload: RestartVideoDownloadUseCase by lazy { org.koin.core.context.GlobalContext.get().get() }

    val scope: CoroutineScope by lazy {
        org.koin.core.context.GlobalContext.get().get(org.koin.core.qualifier.named("IoApplicationScope"))
    }

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val downloadId = intent.getLongExtra(EXTRA_DOWNLOAD_ID, 0L).takeIf { it > 0L } ?: return
        val pendingResult = goAsync()
        scope.launch {
            try {
                when (intent.action) {
                    ACTION_PAUSE -> pause(downloadId)
                    ACTION_RESUME -> resume(downloadId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun pause(downloadId: Long) {
        pauseVideoDownload(downloadId)
    }

    private suspend fun resume(downloadId: Long) {
        restartVideoDownload(downloadId)
    }

    companion object {
        const val ACTION_PAUSE = "su.afk.yummy.tv.action.PAUSE_VIDEO_DOWNLOAD"
        const val ACTION_RESUME = "su.afk.yummy.tv.action.RESUME_VIDEO_DOWNLOAD"
        const val EXTRA_DOWNLOAD_ID = "download_id"
    }
}
