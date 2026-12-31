package su.afk.yummy.tv.core.common.player

import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import kotlin.concurrent.Volatile

/**
 * Реестр резервных узлов okcdn для прозрачного переезда на уровне HTTP-запроса.
 */
object OkCdnHostFailover {
    /** Сколько основной узел считается отказавшим, прежде чем его снова попробуют первым (5 мин). */
    private const val DEAD_TTL_NANOS = 5L * 60L * 1_000_000_000L

    @Volatile
    private var failoverByHost: Map<String, String> = emptyMap()

    @Volatile
    private var deadSinceNanos: Map<String, Long> = emptyMap()

    /** Запоминает резервный узел для [primaryHost]. Пустые и совпадающие хосты игнорируются. */
    fun register(
        primaryHost: String,
        failoverHost: String,
    ) {
        val primary = primaryHost.trim().lowercase()
        val failover = failoverHost.trim().lowercase()
        if (primary.isEmpty() || failover.isEmpty() || primary == failover) return
        failoverByHost = failoverByHost + (primary to failover)
    }

    /** Резервный узел для [host] или null: пара не зарегистрирована. */
    fun failoverFor(host: String): String? = failoverByHost[host.lowercase()]

    /** Отмечает [host] как отказавший: следующие запросы пойдут сразу на резервный. */
    fun markDead(
        host: String,
        nowNanos: Long = currentEpochMillis() * 1_000_000L,
    ) {
        deadSinceNanos = deadSinceNanos + (host.lowercase() to nowNanos)
    }

    /** Отказал ли [host] недавно. По истечении срока узел снова пробуют первым. */
    fun isDead(
        host: String,
        nowNanos: Long = currentEpochMillis() * 1_000_000L,
    ): Boolean {
        val key = host.lowercase()
        val since = deadSinceNanos[key] ?: return false
        if (nowNanos - since < DEAD_TTL_NANOS) return true
        deadSinceNanos = deadSinceNanos - key
        return false
    }
}
