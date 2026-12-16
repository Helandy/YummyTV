package su.afk.yummy.tv.core.analytics.logcat

import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider

internal class NoOpAnalyticsDeviceIdProvider() : AnalyticsDeviceIdProvider {

    override suspend fun deviceId(): String? = null
}
