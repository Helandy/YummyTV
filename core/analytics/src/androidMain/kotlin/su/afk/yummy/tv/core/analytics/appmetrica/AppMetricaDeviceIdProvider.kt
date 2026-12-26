package su.afk.yummy.tv.core.analytics.appmetrica

import android.content.Context
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.StartupParamsCallback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.backend.AnalyticsActivationState
import kotlin.coroutines.resume

internal class AppMetricaDeviceIdProvider(
    private val context: Context,
    private val activationState: AnalyticsActivationState,
) : AnalyticsDeviceIdProvider {

    override suspend fun deviceId(): String? {
        // Пустой ключ — AppMetrica не активирована, ID не существует.
        if (!activationState.isActivated) return null
        return try {
            requestDeviceIdHash() ?: AppMetrica.getDeviceId(context)?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
    }

    /** Десятичный хэш DeviceID — именно он показывается в интерфейсе AppMetrica. */
    private suspend fun requestDeviceIdHash(): String? = suspendCancellableCoroutine { continuation ->
        val callback = object : StartupParamsCallback {
            override fun onReceive(result: StartupParamsCallback.Result?) {
                if (continuation.isActive) continuation.resume(result?.deviceIdHash?.takeIf { it.isNotBlank() })
            }

            override fun onRequestError(
                reason: StartupParamsCallback.Reason,
                result: StartupParamsCallback.Result?,
            ) {
                if (continuation.isActive) continuation.resume(result?.deviceIdHash?.takeIf { it.isNotBlank() })
            }
        }
        AppMetrica.requestStartupParams(
            context,
            callback,
            listOf(StartupParamsCallback.APPMETRICA_DEVICE_ID_HASH),
        )
    }
}
