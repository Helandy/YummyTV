package su.afk.yummy.tv.core.network.yani.realtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Контролирует живость WebSocket через периодический `ping` и ожидание `pong`.
 *
 * Если сервер не ответил `pong` за [pongTimeoutMs], вызывает [onTimeout] — это позволяет
 * обнаруживать «зависшие» полуоткрытые соединения, по которым ОС не прислала `onClosed`.
 */
internal class YaniSocketHeartbeat(
    private val scope: CoroutineScope,
) {
    private val lock = Any()
    private var pingJob: Job? = null
    private var pongJob: Job? = null

    fun start(
        pingIntervalMs: Long,
        pongTimeoutMs: Long,
        onSendPing: () -> Boolean,
        onTimeout: () -> Unit,
    ) {
        stop()
        val job = scope.launch {
            while (isActive) {
                delay(pingIntervalMs)
                if (!onSendPing()) break
                schedulePongWatchdog(pongTimeoutMs, onTimeout)
            }
        }
        synchronized(lock) { pingJob = job }
    }

    fun onPongReceived() {
        synchronized(lock) {
            pongJob?.cancel()
            pongJob = null
        }
    }

    fun stop() {
        synchronized(lock) {
            pingJob?.cancel()
            pingJob = null
            pongJob?.cancel()
            pongJob = null
        }
    }

    private fun schedulePongWatchdog(pongTimeoutMs: Long, onTimeout: () -> Unit) {
        synchronized(lock) {
            if (pongJob?.isActive == true) return
            pongJob = scope.launch {
                delay(pongTimeoutMs)
                onTimeout()
            }
        }
    }
}
