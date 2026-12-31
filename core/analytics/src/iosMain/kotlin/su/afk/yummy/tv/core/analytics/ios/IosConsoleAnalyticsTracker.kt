package su.afk.yummy.tv.core.analytics.ios

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker

/** Debug-трекер для iOS (аналог Android `LogcatAnalyticsTracker`): пишет в консоль Xcode без отправки в AppMetrica. */
internal class IosConsoleAnalyticsTracker : AnalyticsTracker {

    override fun track(
        eventName: String,
        params: Map<String, String>,
    ) {
        val normalizedName = eventName.trim()
        if (normalizedName.isEmpty()) return
        if (params.isEmpty()) {
            log(TAG, null) { "Would send analytics event: $normalizedName" }
        } else {
            log(TAG, null) { "Would send analytics event: $normalizedName, params=$params" }
        }
    }

    override fun reportError(
        message: String,
        throwable: Throwable,
        groupIdentifier: String?,
    ) {
        val normalizedMessage = message.trim()
        if (normalizedMessage.isEmpty()) return
        log(TAG, throwable) {
            "Would send analytics error: message=$normalizedMessage, group=$groupIdentifier"
        }
    }

    override fun log(
        tag: String,
        throwable: Throwable?,
        message: () -> String,
    ) {
        val body = if (throwable == null) {
            "[$tag] ${message()}"
        } else {
            "[$tag] ${message()}\n${throwable.stackTraceToString()}"
        }
        println(body)
    }

    private companion object {
        const val TAG = "Analytics"
    }
}
