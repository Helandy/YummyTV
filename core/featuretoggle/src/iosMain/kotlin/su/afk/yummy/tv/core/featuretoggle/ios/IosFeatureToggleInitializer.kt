package su.afk.yummy.tv.core.featuretoggle.ios

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleState

/**
 * Инициализатор и обновитель Varioqub на iOS.
 * Полностью повторяет поведение Android (`VarioqubFeatureToggleInitializer`):
 * - В Debug: без адаптера AppMetrica, throttle 2s, логи включены.
 * - В Release: с `VarioqubAppMetricaAdapter`, throttle 60s, логи выключены.
 */
class IosFeatureToggleInitializer internal constructor(
    private val bridge: IosVarioqubBridge?,
    private val featureToggleState: FeatureToggleState,
    private val analyticsTracker: AnalyticsTracker,
    private val isDebug: Boolean,
) {

    fun initialize(clientId: String) {
        val currentBridge = bridge
        val normalizedClientId = clientId.trim()
        if (currentBridge == null || normalizedClientId.isEmpty()) {
            featureToggleState.markNotInitialized()
            return
        }

        runCatching {
            val throttleIntervalSeconds = if (isDebug) {
                DEBUG_THROTTLE_INTERVAL_SECONDS
            } else {
                RELEASE_THROTTLE_INTERVAL_SECONDS
            }
            currentBridge.initialize(
                clientId = normalizedClientId,
                useAppMetricaAdapter = !isDebug,
                throttleIntervalSeconds = throttleIntervalSeconds,
                enableLogs = isDebug,
            )
            featureToggleState.markInitialized()
            activateConfig(currentBridge)
            fetchConfig(currentBridge)
        }.onFailure { throwable ->
            featureToggleState.markNotInitialized()
            analyticsTracker.log(TAG, throwable) { "Failed to initialize feature toggles" }
        }
    }

    fun refresh() {
        val currentBridge = bridge ?: return
        if (!featureToggleState.isInitialized) return
        fetchConfig(currentBridge)
    }

    private fun fetchConfig(currentBridge: IosVarioqubBridge) {
        currentBridge.fetchConfig(
            onSuccess = {
                analyticsTracker.log(TAG) { "Feature toggles fetched successfully" }
                activateConfig(currentBridge)
            },
            onError = { message ->
                analyticsTracker.log(TAG) { "Failed to fetch feature toggles: $message" }
            },
        )
    }

    private fun activateConfig(currentBridge: IosVarioqubBridge) {
        currentBridge.activateConfig {
            analyticsTracker.log(TAG) { "Feature toggles activated" }
            featureToggleState.notifyConfigActivated()
        }
    }

    private companion object {
        const val TAG = "FeatureToggles"
        const val DEBUG_THROTTLE_INTERVAL_SECONDS = 2L
        const val RELEASE_THROTTLE_INTERVAL_SECONDS = 60L
    }
}
