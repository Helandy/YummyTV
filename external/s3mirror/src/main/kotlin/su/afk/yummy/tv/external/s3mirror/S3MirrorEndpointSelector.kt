package su.afk.yummy.tv.external.s3mirror

/**
 * Управляет порядком базовых URL статического S3/CDN-зеркала в рамках **одного запуска приложения**.
 *
 * По умолчанию используется порядок из конфигурации (например, `[Cloudflare R2, VPS mirror2]`).
 * Если зеркало недоступно (сетевой сбой, таймаут, TLS, 5xx/403), [markUnavailable] переносит его в хвост списка
 * до конца текущего процесса, чтобы все последующие запросы (JSON, постеры, кадры, декор) сразу шли на рабочее зеркало.
 * При перезапуске приложения состояние сбрасывается и снова пробуется первое зеркало.
 * При изменении списка URL (например, обновление Varioqub) состояние сбрасывается автоматически.
 */
class S3MirrorEndpointSelector(
    private val configuredBaseUrlsProvider: () -> List<String>,
) {
    private val lock = Any()
    private var lastConfigured: List<String> = emptyList()
    private val demoted = LinkedHashSet<String>()

    fun orderedBaseUrls(): List<String> {
        val configured = configuredBaseUrlsProvider()
        if (configured.size <= 1) return configured
        synchronized(lock) {
            syncConfigLocked(configured)
            if (demoted.isEmpty()) return configured
            val healthy = configured.filter { it !in demoted }
            val fallback = configured.filter { it in demoted }
            return healthy + fallback
        }
    }

    fun markUnavailable(baseUrl: String) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return
        val configured = configuredBaseUrlsProvider()
        if (configured.size <= 1) return
        synchronized(lock) {
            syncConfigLocked(configured)
            val matched = configured.firstOrNull { it.equals(clean, ignoreCase = true) } ?: return
            demoted.add(matched)
        }
    }

    fun markAvailable(baseUrl: String) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return
        synchronized(lock) {
            demoted.removeAll { it.equals(clean, ignoreCase = true) }
        }
    }

    private fun syncConfigLocked(configured: List<String>) {
        if (configured != lastConfigured) {
            lastConfigured = configured
            demoted.clear()
        }
    }
}
