package su.afk.yummy.tv.core.common.coroutines

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile

/**
 * Поключевой [Mutex] с подсчётом ссылок: запись для ключа атомарно удаляется из карты,
 * как только последний ожидающий или удерживающий лок выходит из [withLock], поэтому карта не растёт.
 */
class KeyedMutex<K : Any> {
    private class Entry(
        val mutex: Mutex = Mutex(),
        var users: Int = 0,
    )

    private val guard = Mutex()
    private val entries = mutableMapOf<K, Entry>()

    @Volatile
    var activeKeyCount: Int = 0
        private set

    /** Регистрируем ожидающего до захвата ключа и снимаем регистрацию даже при отмене. */
    suspend fun <T> withLock(
        key: K,
        action: suspend () -> T,
    ): T {
        val entry = guard.withLock {
            entries.getOrPut(key) { Entry() }.also {
                it.users++
                activeKeyCount = entries.size
            }
        }
        return try {
            entry.mutex.withLock { action() }
        } finally {
            withContext(NonCancellable) {
                guard.withLock {
                    if (--entry.users == 0) entries.remove(key)
                    activeKeyCount = entries.size
                }
            }
        }
    }
}
