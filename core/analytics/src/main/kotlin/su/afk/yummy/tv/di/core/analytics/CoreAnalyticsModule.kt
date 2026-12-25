package su.afk.yummy.tv.di.core.analytics

import org.koin.dsl.module
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.coroutine.ErrorCoroutineAnalytics
import su.afk.yummy.tv.core.analytics.api.initialize.AnalyticsInitializer
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaActivationState
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaAnalyticsInitializer
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaAnalyticsTracker
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaDeviceIdProvider
import su.afk.yummy.tv.core.analytics.coroutine.ErrorCoroutineAnalyticsImpl
import su.afk.yummy.tv.core.analytics.di.AnalyticsModule
import su.afk.yummy.tv.core.analytics.logcat.LogcatAnalyticsTracker
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsInitializer

val coreAnalyticsModule = module {
    single { AppMetricaActivationState() }
    factory { AppMetricaAnalyticsInitializer(activationState = get()) }
    factory { AppMetricaAnalyticsTracker(diagnosticLogSink = get(), activationState = get()) }
    factory { AppMetricaDeviceIdProvider(context = get(), activationState = get()) }
    factory { ErrorCoroutineAnalyticsImpl(analyticsTracker = get()) }
    factory { LogcatAnalyticsTracker() }
    factory { NoOpAnalyticsDeviceIdProvider() }
    factory { NoOpAnalyticsInitializer() }
    single<AnalyticsTracker> { AnalyticsModule.provideAnalyticsTracker(
            appMetricaAnalyticsTracker = get(),
            logcatAnalyticsTracker = get(),
        ) }
    single<AnalyticsInitializer> { AnalyticsModule.provideAnalyticsInitializer(
            appMetricaAnalyticsInitializer = get(),
            noOpAnalyticsInitializer = get(),
        ) }
    single<AnalyticsDeviceIdProvider> { AnalyticsModule.provideAnalyticsDeviceIdProvider(
            appMetricaDeviceIdProvider = get(),
            noOpAnalyticsDeviceIdProvider = get(),
        ) }
    single<ErrorCoroutineAnalytics> { AnalyticsModule.provideErrorAnalyticsReporter(
            errorCoroutineAnalyticsReporterImpl = get(),
        ) }
}
