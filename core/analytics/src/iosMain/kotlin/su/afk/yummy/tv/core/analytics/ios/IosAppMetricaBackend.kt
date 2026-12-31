package su.afk.yummy.tv.core.analytics.ios

import su.afk.yummy.tv.core.analytics.backend.AnalyticsBackend

internal class IosAppMetricaBackend(private val bridge: IosAppMetricaBridge) : AnalyticsBackend {

    override fun reportEvent(
        name: String,
        params: Map<String, String>,
    ) {
        bridge.reportEvent(name = name, params = params)
    }

    override fun reportError(
        message: String,
        throwable: Throwable,
        groupIdentifier: String?,
    ) {
        val identifier = groupIdentifier ?: (throwable::class.simpleName ?: DEFAULT_ERROR_IDENTIFIER)
        bridge.reportError(
            identifier = identifier,
            message = message,
            stackTrace = throwable.stackTraceToString(),
        )
    }

    override fun sendEventsBuffer() {
        bridge.sendEventsBuffer()
    }

    private companion object {
        const val DEFAULT_ERROR_IDENTIFIER = "KotlinError"
    }
}
