package su.afk.yummy.tv.ios.outbox

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import kotlin.concurrent.Volatile

/**
 * Планировщик отправки офлайн-мутаций на iOS.
 * Выполняет [PendingMutationFlusher.flush] в фоновом scope, объединяя параллельные запросы,
 * и автоматически запускает повторную отправку при появлении сети или возврате в foreground.
 */
internal class IosPendingMutationSyncScheduler(
    private val scope: CoroutineScope,
    private val flusherProvider: () -> PendingMutationFlusher,
    private val connectivityMonitor: NetworkConnectivityMonitor,
) : PendingMutationSyncScheduler {

    private val flushMutex = Mutex()
    private var observerJob: Job? = null

    @Volatile
    private var pendingReschedule: Boolean = false

    fun startObserving() {
        if (observerJob?.isActive == true) return
        observerJob = scope.launch {
            connectivityMonitor.isOnline
                .filter { it }
                .collect {
                    scheduleFlush()
                }
        }
    }

    override fun scheduleFlush() {
        if (flushMutex.isLocked) {
            pendingReschedule = true
            return
        }
        scope.launch {
            flushLoop()
        }
    }

    private suspend fun flushLoop() {
        flushMutex.withLock {
            do {
                pendingReschedule = false
                try {
                    flusherProvider().flush()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Повторим при следующем триггере сети или возврате в foreground.
                }
            } while (pendingReschedule)
        }
    }
}
