package su.afk.yummy.tv.core.analytics.ios

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.backend.AnalyticsActivationState
import kotlin.coroutines.resume

internal class IosAnalyticsDeviceIdProvider(
    private val bridge: IosAppMetricaBridge,
    private val activationState: AnalyticsActivationState,
) : AnalyticsDeviceIdProvider {

    override suspend fun deviceId(): String? {
        if (!activationState.isActivated) return null
        return try {
            suspendCancellableCoroutine { continuation ->
                bridge.requestDeviceIdHash { hash ->
                    if (continuation.isActive) {
                        continuation.resume(hash?.takeIf { it.isNotBlank() })
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
    }
}
