package su.afk.yummy.tv.data.update.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import su.afk.yummy.tv.data.update.notification.UpdateDownloadNotificationService
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState

/** Foreground-сервис загрузки APK: живёт, пока файл скачивается, даже если приложение свёрнуто. */

internal class UpdateDownloadService : Service() {

    val runner: UpdateDownloadRunner by lazy { org.koin.core.context.GlobalContext.get().get() }

    val notifications: UpdateDownloadNotificationService by lazy { org.koin.core.context.GlobalContext.get().get() }

    val stateHolder: UpdateDownloadStateHolder by lazy { org.koin.core.context.GlobalContext.get().get() }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var downloadUrl: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_START -> intent.getStringExtra(EXTRA_URL)?.let { startDownload(it) } ?: stopSelf()
            ACTION_CANCEL -> cancelDownload()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startDownload(url: String) {
        // Обязателен в течение нескольких секунд после startForegroundService, поэтому первым делом.
        startInForeground(notifications.createProgress(progressPercent = 0))
        if (downloadJob?.isActive == true && downloadUrl == url) return

        val previous = downloadJob
        downloadUrl = url
        downloadJob = scope.launch {
            // Старая загрузка делит с новой update.apk.part: ждём её выхода, иначе она удалит чужой файл.
            previous?.cancelAndJoin()
            val self = currentCoroutineContext()[Job]
            val result = runner.run(url) { percent ->
                notifications.notify(notifications.createProgress(percent))
            }
            // Пришла более новая загрузка — сервис и уведомление теперь её, не гасим.
            if (downloadJob === self) finish()
            if (result is UpdateDownloadState.Downloaded) notifications.showDownloaded()
        }
    }

    private fun cancelDownload() {
        downloadUrl?.let { stateHolder.update(it, UpdateDownloadState.Idle) }
        downloadJob?.cancel()
        finish()
    }

    private fun startInForeground(notification: Notification) {
        ServiceCompat.startForeground(
            this,
            UpdateDownloadNotificationService.NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private fun finish() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "su.afk.yummy.tv.update.download.START"
        const val ACTION_CANCEL = "su.afk.yummy.tv.update.download.CANCEL"
        const val EXTRA_URL = "url"
    }
}
