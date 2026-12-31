package su.afk.yummy.tv.core.analytics.appmetrica

import io.appmetrica.analytics.AppMetrica
import su.afk.yummy.tv.core.analytics.backend.AnalyticsBackend

internal object AppMetricaBackend : AnalyticsBackend {

    override fun reportEvent(
        name: String,
        params: Map<String, String>,
    ) {
        if (params.isEmpty()) {
            AppMetrica.reportEvent(name)
        } else {
            AppMetrica.reportEvent(name, params)
        }
    }

    override fun reportError(
        message: String,
        throwable: Throwable,
        groupIdentifier: String?,
    ) {
        if (groupIdentifier == null) {
            AppMetrica.reportError(message, throwable)
        } else {
            AppMetrica.reportError(groupIdentifier, message, throwable)
        }
    }

    override fun sendEventsBuffer() {
        AppMetrica.sendEventsBuffer()
    }
}
