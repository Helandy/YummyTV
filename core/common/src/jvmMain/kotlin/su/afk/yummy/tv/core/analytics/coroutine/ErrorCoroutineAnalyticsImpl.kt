package su.afk.yummy.tv.core.analytics.coroutine

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.coroutine.ErrorCoroutineAnalytics

class ErrorCoroutineAnalyticsImpl(private val analyticsTracker: AnalyticsTracker) : ErrorCoroutineAnalytics {

    override fun reportCoroutineError(
        owner: String,
        throwable: Throwable,
    ) {
        analyticsTracker.reportError(
            groupIdentifier = ERROR_IDENTIFIER,
            message = buildErrorMessage(owner, throwable),
            throwable = throwable,
        )
    }

    private fun buildErrorMessage(
        owner: String,
        throwable: Throwable,
    ): String = "$owner: ${throwable::class.java.name}"

    private companion object {
        const val ERROR_IDENTIFIER = "coroutine_error"
    }
}
