package su.afk.yummy.tv.di.core.utils

import coil3.disk.DiskCache
import kotlinx.coroutines.CoroutineScope
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogSink
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.utils.coroutines.SystemAppClock
import su.afk.yummy.tv.core.utils.coroutines.TrustedAppClock
import su.afk.yummy.tv.core.utils.coroutines.di.CoroutineScopesModule
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.core.utils.kodik.ResolveKodikThumbnailUrlUseCase
import su.afk.yummy.tv.core.utils.kodik.di.KodikNetworkModule
import su.afk.yummy.tv.core.utils.logging.AppLogCollector
import su.afk.yummy.tv.core.utils.logging.AppLogDiagnosticSink
import su.afk.yummy.tv.core.utils.logging.AppLogExporter
import su.afk.yummy.tv.core.utils.logging.AppLogFileStore
import su.afk.yummy.tv.core.utils.system.CacheStorageInspector
import su.afk.yummy.tv.core.utils.system.DeviceHashProvider

val coreUtilsModule = module {
    single { SystemAppClock() }
    single { TrustedAppClock(context = get()) }
    single {
        KodikThumbnailCacheIO(
            diskCache = get(named("KodikThumbnailDiskCache")),
            httpClient = get(named("KodikHttpClient")),
        )
    }
    single {
        ResolveKodikThumbnailUrlUseCase(
            httpClient = get(named("KodikHttpClient")),
            scope = get(named("IoApplicationScope")),
            userAgents = get(),
            clock = get(),
        )
    }
    single {
        AppLogCollector(
            context = get(),
            scope = get(named("IoApplicationScope")),
            store = get(),
            recordingSettings = get(),
        )
    }
    single { AppLogDiagnosticSink(store = get(), recordingSettings = get()) }
    single { AppLogExporter(context = get(), store = get()) }
    single { AppLogFileStore(context = get()) }
    single { CacheStorageInspector(context = get()) }
    single { DeviceHashProvider(context = get()) }
    factory<AppClock> { get<TrustedAppClock>() }
    single<CoroutineScope>(named("IoApplicationScope")) { CoroutineScopesModule.provideIoApplicationScope() }
    single<CoroutineScope>(named("DefaultApplicationScope")) { CoroutineScopesModule.provideDefaultApplicationScope() }
    single<DiskCache>(named("KodikThumbnailDiskCache")) {
        KodikNetworkModule.provideKodikThumbnailDiskCache(
            context = get(),
        )
    }
    factory<DiagnosticLogSink> { get<AppLogDiagnosticSink>() }
}
