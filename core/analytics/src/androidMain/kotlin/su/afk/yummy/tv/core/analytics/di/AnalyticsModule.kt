package su.afk.yummy.tv.core.analytics.di

import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.coroutine.ErrorCoroutineAnalytics
import su.afk.yummy.tv.core.analytics.api.initialize.AnalyticsInitializer
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaAnalyticsInitializer
import su.afk.yummy.tv.core.analytics.appmetrica.AppMetricaDeviceIdProvider
import su.afk.yummy.tv.core.analytics.backend.ReportingAnalyticsTracker
import su.afk.yummy.tv.core.analytics.coroutine.ErrorCoroutineAnalyticsImpl
import su.afk.yummy.tv.core.analytics.logcat.LogcatAnalyticsTracker
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsInitializer

internal object AnalyticsModule {

    fun provideAnalyticsTracker(
        isDebug: Boolean,
        reportingAnalyticsTracker: ReportingAnalyticsTracker,
        logcatAnalyticsTracker: LogcatAnalyticsTracker,
    ): AnalyticsTracker =
        if (isDebug) logcatAnalyticsTracker else reportingAnalyticsTracker

    fun provideAnalyticsInitializer(
        isDebug: Boolean,
        appMetricaAnalyticsInitializer: AppMetricaAnalyticsInitializer,
        noOpAnalyticsInitializer: NoOpAnalyticsInitializer,
    ): AnalyticsInitializer =
        if (isDebug) noOpAnalyticsInitializer else appMetricaAnalyticsInitializer

    fun provideAnalyticsDeviceIdProvider(
        isDebug: Boolean,
        appMetricaDeviceIdProvider: AppMetricaDeviceIdProvider,
        noOpAnalyticsDeviceIdProvider: NoOpAnalyticsDeviceIdProvider,
    ): AnalyticsDeviceIdProvider =
        if (isDebug) noOpAnalyticsDeviceIdProvider else appMetricaDeviceIdProvider

    fun provideErrorAnalyticsReporter(
        errorCoroutineAnalyticsReporterImpl: ErrorCoroutineAnalyticsImpl,
    ): ErrorCoroutineAnalytics = errorCoroutineAnalyticsReporterImpl
}
