package su.afk.yummy.tv.core.network.yani

import io.ktor.http.Headers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import su.afk.yummy.tv.core.model.settings.YaniApiQuota

/**
 * Отслеживает актуальный остаток квоты запросов к `api.yani.tv` по заголовкам ответа
 * `X-Quota-Limit`, `X-Quota-Remaining` и `X-Quota-Reset`.
 */
class YaniQuotaTracker {
    private val _quota = MutableStateFlow<YaniApiQuota?>(null)
    val quota: StateFlow<YaniApiQuota?> = _quota.asStateFlow()

    fun onResponseHeaders(headers: Headers) {
        val limit = headers[HEADER_LIMIT]?.trim()?.toLongOrNull() ?: return
        val remaining = headers[HEADER_REMAINING]?.trim()?.toLongOrNull() ?: return
        if (limit <= 0L) return
        val reset = headers[HEADER_RESET]?.trim()?.toLongOrNull()
        _quota.value = YaniApiQuota(
            limit = limit,
            remaining = remaining.coerceAtLeast(0L),
            resetAtEpochSeconds = reset,
        )
    }

    fun clear() {
        _quota.value = null
    }

    companion object {
        const val HEADER_LIMIT = "X-Quota-Limit"
        const val HEADER_REMAINING = "X-Quota-Remaining"
        const val HEADER_RESET = "X-Quota-Reset"
    }
}
