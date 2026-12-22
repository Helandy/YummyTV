package su.afk.yummy.tv.android.outbox

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import su.afk.yummy.tv.data.main.outbox.PendingMutationFlushRunner

/** Фоновый прогон очереди отложенных мутаций; сама логика и порядок записей — в [PendingMutationFlushRunner]. */

class PendingMutationSyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val flushRunner: PendingMutationFlushRunner,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result =
        if (flushRunner.flush()) Result.success() else Result.retry()
}
