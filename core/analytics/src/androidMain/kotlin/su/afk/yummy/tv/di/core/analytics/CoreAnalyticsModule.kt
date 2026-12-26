package su.afk.yummy.tv.di.core.analytics

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.coroutine.ErrorCoroutineAnalytics
import su.afk.yummy.tv.core.analytics.api.initialize.AnalyticsInitializer
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaAnalyticsInitializer
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaBackend
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaDeviceIdProvider
import su.afk.yummy.tv.core.analytics.backend.AnalyticsActivationState
import su.afk.yummy.tv.core.analytics.backend.ReportingAnalyticsTracker
import su.afk.yummy.tv.core.analytics.coroutine.ErrorCoroutineAnalyticsImpl
import su.afk.yummy.tv.core.analytics.di.AnalyticsModule
import su.afk.yummy.tv.core.analytics.logcat.LogcatAnalyticsTracker
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsInitializer

val coreAnalyticsModule = module {
    single { AnalyticsActivationState() }
    factory { AppMetricaAnalyticsInitializer(activationState = get()) }
    factory {
        ReportingAnalyticsTracker(
            backend = AppMetricaBackend,
            diagnosticLogSink = get(),
            activationState = get(),
        )
    }
    factory { AppMetricaDeviceIdProvider(context = get(), activationState = get()) }
    factory { ErrorCoroutineAnalyticsImpl(analyticsTracker = get()) }
    factory { LogcatAnalyticsTracker() }
    factory { NoOpAnalyticsDeviceIdProvider() }
    factory { NoOpAnalyticsInitializer() }
    single<AnalyticsTracker> {
        AnalyticsModule.provideAnalyticsTracker(
            isDebug = get(named("isDebug")),
            reportingAnalyticsTracker = get(),
            logcatAnalyticsTracker = get(),
        )
    }
    single<AnalyticsInitializer> {
        AnalyticsModule.provideAnalyticsInitializer(
            isDebug = get(named("isDebug")),
            appMetricaAnalyticsInitializer = get(),
            noOpAnalyticsInitializer = get(),
        )
    }
    single<AnalyticsDeviceIdProvider> {
        AnalyticsModule.provideAnalyticsDeviceIdProvider(
            isDebug = get(named("isDebug")),
            appMetricaDeviceIdProvider = get(),
            noOpAnalyticsDeviceIdProvider = get(),
        )
    }
    single<ErrorCoroutineAnalytics> {
        AnalyticsModule.provideErrorAnalyticsReporter(
            errorCoroutineAnalyticsReporterImpl = get(),
        )
    }
}
