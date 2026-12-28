package su.afk.yummy.tv.android.startup

import android.content.Context
import androidx.tracing.trace
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.android.episodepush.NewEpisodePushScheduler
import su.afk.yummy.tv.android.outbox.AndroidPendingMutationSyncScheduler
import su.afk.yummy.tv.android.outbox.PendingMutationOnlineFlusher
import su.afk.yummy.tv.core.tv.HomeFeedRefreshScheduler
import su.afk.yummy.tv.core.utils.coroutines.TrustedAppClock

/**
 * Запускает фоновые работы процесса вне main-потока: доверенное время, периодические задачи
 * WorkManager и синхронизацию пуш-подписки с сессией.
 */

class BackgroundWorkStarter(
    private val context: Context,
    private val trustedAppClock: TrustedAppClock,
    private val homeFeedRefreshScheduler: HomeFeedRefreshScheduler,
    private val newEpisodePushScheduler: NewEpisodePushScheduler,
    private val pendingMutationSyncScheduler: AndroidPendingMutationSyncScheduler,
    private val pendingMutationOnlineFlusher: PendingMutationOnlineFlusher,
    private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch { trace("App.trustedTime") { trustedAppClock.start() } }
        // Периодические задачи с KEEP: первый WorkManager.getInstance() поднимает WorkManager и
        // его Room-базу, на main это стоило бы каждому холодному старту.
        scope.launch {
            trace("App.schedulers") {
                homeFeedRefreshScheduler.schedule()
                newEpisodePushScheduler.scheduleLibraryPush()
                // Снимаем фоновый префетч карточек, если он оставался запланирован с прошлых версий.
                WorkManager.getInstance(context).cancelUniqueWork(LEGACY_DETAILS_PREFETCH_WORK_NAME)
                pendingMutationSyncScheduler.schedule()
                pendingMutationOnlineFlusher.start()
            }
        }
        scope.launch { newEpisodePushScheduler.syncProfilePushWithSession() }
    }

    private companion object {
        const val LEGACY_DETAILS_PREFETCH_WORK_NAME = "details_prefetch"
    }
}
