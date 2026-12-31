package su.afk.yummy.tv.core.analytics.api

object NoOpAnalyticsTracker : AnalyticsTracker {
    override fun track(
        eventName: String,
        params: Map<String, String>,
    ) = Unit
    override fun reportError(
        message: String,
        throwable: Throwable,
        groupIdentifier: String?,
    ) = Unit
    override fun log(
        tag: String,
        throwable: Throwable?,
        message: () -> String,
    ) = Unit
}
