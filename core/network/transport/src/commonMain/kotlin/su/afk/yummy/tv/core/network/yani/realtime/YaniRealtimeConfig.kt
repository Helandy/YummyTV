package su.afk.yummy.tv.core.network.yani.realtime

import kotlin.math.min
import kotlin.random.Random

/**
 * Тайминги и политика переподключения для [DefaultYaniRealtimeClient].
 *
 * @property pingIntervalMs интервал отправки `ping`-фреймов в миллисекундах.
 * @property pongTimeoutMs максимальное ожидание ответа `pong` до принудительного переподключения.
 * @property idleGraceMs задержка закрытия сокета после отписки последнего коллектора.
 * @property backoffDelayMs функция расчёта паузы между попытками переподключения по номеру попытки.
 */
data class YaniRealtimeConfig(
    val pingIntervalMs: Long = DEFAULT_PING_INTERVAL_MS,
    val pongTimeoutMs: Long = DEFAULT_PONG_TIMEOUT_MS,
    val idleGraceMs: Long = DEFAULT_IDLE_GRACE_MS,
    val backoffDelayMs: (attempt: Int) -> Long = ::defaultBackoffDelayMs,
) {
    companion object {
        const val DEFAULT_PING_INTERVAL_MS = 30_000L
        const val DEFAULT_PONG_TIMEOUT_MS = 10_000L
        const val DEFAULT_IDLE_GRACE_MS = 3_000L
        private const val MAX_BACKOFF_MS = 30_000L
        private const val MAX_BACKOFF_EXPONENT = 5
        private const val BASE_BACKOFF_MS = 1_000L

        fun defaultBackoffDelayMs(attempt: Int): Long {
            val exp = min(attempt, MAX_BACKOFF_EXPONENT)
            val base = min(MAX_BACKOFF_MS, BASE_BACKOFF_MS shl exp)
            val jitter = 0.75 + Random.nextDouble() * 0.5
            return (base * jitter).toLong()
        }
    }
}
