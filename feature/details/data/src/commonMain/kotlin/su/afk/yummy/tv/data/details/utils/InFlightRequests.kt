package su.afk.yummy.tv.data.details.utils

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Публикуем ленивый запрос до запуска, чтобы конкурирующие вызовы получили один Deferred. */
internal class InFlightRequests<K : Any, V> {
    private val entries = MutableStateFlow<Map<K, Lazy<Deferred<V>>>>(emptyMap())

    fun getOrCreateInFlight(
        key: K,
        create: () -> Deferred<V>,
    ): Deferred<V> {
        val candidate = lazy(create)
        while (true) {
            val snapshot = entries.value
            snapshot[key]?.let { return it.value }
            if (!entries.compareAndSet(snapshot, snapshot + (key to candidate))) continue
            try {
                val request = candidate.value
                request.invokeOnCompletion { remove(key, candidate) }
                return request
            } catch (error: Throwable) {
                remove(key, candidate)
                throw error
            }
        }
    }

    private fun remove(
        key: K,
        expected: Lazy<Deferred<V>>,
    ) {
        entries.update { if (it[key] === expected) it - key else it }
    }

    operator fun get(key: K) = entries.value[key]?.value
    operator fun set(
        key: K,
        value: Deferred<V>,
    ) {
        entries.update { it + (key to lazyOf(value)) }
    }

    fun isEmpty() = entries.value.isEmpty()
    fun containsKey(key: K) = key in entries.value
}
