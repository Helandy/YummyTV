package su.afk.yummy.tv.core.common.coroutines

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Поключевой [Mutex] с подсчётом ссылок: запись для ключа атомарно удаляется из карты,
 * как только последний ожидающий или удерживающий лок выходит из [withLock], поэтому карта не растёт.
 */
class KeyedMutex<K : Any> {
    private class Entry(
        val mutex: Mutex = Mutex(),
        var users: Int = 0,
    )

    private val entries = ConcurrentHashMap<K, Entry>()

    /** Число ключей, по которым прямо сейчас удерживается или ожидается блокировка. */
    val activeKeyCount: Int
        get() = entries.size

    suspend fun <T> withLock(key: K, action: suspend () -> T): T {
        val entry = checkNotNull(
            entries.compute(key) { _, current ->
                (current ?: Entry()).also { it.users++ }
            },
        )
        return try {
            entry.mutex.withLock { action() }
        } finally {
            entries.compute(key) { _, current ->
                if (current !== entry) {
                    current
                } else {
                    current.users--
                    if (current.users <= 0) null else current
                }
            }
        }
    }
}
