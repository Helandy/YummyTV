package su.afk.yummy.tv.core.analytics.ios

import su.afk.yummy.tv.core.analytics.backend.AnalyticsActivationState

/**
 * Инициализатор аналитики на iOS.
 * В Debug или при отсутствии моста/ключа остаётся no-op (как на Android).
 */
class IosAnalyticsInitializer internal constructor(
    private val bridge: IosAppMetricaBridge?,
    private val activationState: AnalyticsActivationState,
    private val isDebug: Boolean,
) {
    fun initialize(apiKey: String) {
        if (isDebug || bridge == null) return
        val trimmedApiKey = apiKey.trim()
        if (trimmedApiKey.isEmpty()) return
        bridge.activate(trimmedApiKey)
        activationState.markActivated()
    }
}
