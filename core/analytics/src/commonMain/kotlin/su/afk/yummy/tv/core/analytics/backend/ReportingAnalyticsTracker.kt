package su.afk.yummy.tv.core.analytics.backend

import io.ktor.client.plugins.ResponseException
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogSink
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.model.error.isHttpNotFound
import su.afk.yummy.tv.core.model.error.isReportableError

internal class ReportingAnalyticsTracker(
    private val backend: AnalyticsBackend,
    private val diagnosticLogSink: DiagnosticLogSink,
    private val activationState: AnalyticsActivationState,
) : AnalyticsTracker {

    override fun track(
        eventName: String,
        params: Map<String, String>,
    ) {
        val normalizedEventName = eventName.trim()
        if (normalizedEventName.isEmpty()) return
        if (!activationState.isActivated) return
        backend.reportEvent(normalizedEventName, params)
    }

    override fun reportError(
        message: String,
        throwable: Throwable,
        groupIdentifier: String?,
    ) {
        val normalizedMessage = message.trim()
        if (normalizedMessage.isEmpty()) return
        if (!throwable.isReportableError()) return
        if (!activationState.isActivated) return
        if (throwable.isHttpNotFound()) {
            // Штатный 404 — событие, а не error-лог.
            track(
                EVENT_API_NOT_FOUND,
                analyticsParamsOf(
                    "source" to groupIdentifier,
                    "url" to (throwable as? ResponseException)?.response?.call?.request?.url?.toString(),
                ),
            )
            return
        }
        val normalizedGroup = groupIdentifier?.trim().orEmpty().ifEmpty { null }
        backend.reportError(
            message = normalizedMessage,
            throwable = throwable,
            groupIdentifier = normalizedGroup,
        )
        backend.sendEventsBuffer()
    }

    override fun log(
        tag: String,
        throwable: Throwable?,
        message: () -> String,
    ) {
        // Free-form diagnostics are never forwarded to production analytics. Only whitelisted tags
        // are kept, and only in the app log file; the rest stays a no-op.
        if (tag !in PersistedLogTags.persisted) return
        diagnosticLogSink.write(tag, throwable, message())
    }

    private companion object {
        const val EVENT_API_NOT_FOUND = "api_not_found"
    }
}
