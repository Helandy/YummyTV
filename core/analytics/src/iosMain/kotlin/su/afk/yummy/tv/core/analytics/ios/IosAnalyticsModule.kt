package su.afk.yummy.tv.core.analytics.ios

import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.NoOpAnalyticsTracker
import su.afk.yummy.tv.core.analytics.backend.AnalyticsActivationState
import su.afk.yummy.tv.core.analytics.backend.ReportingAnalyticsTracker
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsDeviceIdProvider

fun iosAnalyticsModule(
    bridge: IosAppMetricaBridge?,
    isDebug: Boolean,
): Module = module {
    single { AnalyticsActivationState() }
    single {
        IosAnalyticsInitializer(
            bridge = bridge,
            activationState = get(),
            isDebug = isDebug,
        )
    }
    single<AnalyticsTracker> {
        when {
            isDebug -> IosConsoleAnalyticsTracker()
            bridge != null -> ReportingAnalyticsTracker(
                backend = IosAppMetricaBackend(bridge),
                diagnosticLogSink = get(),
                activationState = get(),
            )
            else -> NoOpAnalyticsTracker
        }
    }
    single<AnalyticsDeviceIdProvider> {
        if (isDebug || bridge == null) {
            NoOpAnalyticsDeviceIdProvider()
        } else {
            IosAnalyticsDeviceIdProvider(
                bridge = bridge,
                activationState = get(),
            )
        }
    }
}
