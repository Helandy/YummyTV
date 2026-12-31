package su.afk.yummy.tv.core.analytics.backend

/**
 * Минимальный платформенный порт отправки событий и ошибок в аналитический SDK.
 * На Android реализуется поверх AppMetrica Android SDK, на iOS — поверх Swift-моста к AppMetrica iOS SDK.
 */
internal interface AnalyticsBackend {
    fun reportEvent(
        name: String,
        params: Map<String, String>,
    )

    fun reportError(
        message: String,
        throwable: Throwable,
        groupIdentifier: String?,
    )

    fun sendEventsBuffer()
}
