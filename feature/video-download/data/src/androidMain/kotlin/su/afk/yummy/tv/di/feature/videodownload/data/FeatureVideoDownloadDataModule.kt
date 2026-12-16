package su.afk.yummy.tv.di.feature.videodownload.data

import su.afk.yummy.tv.data.videodownload.repository.createAndroidDownloadStreamRefresher
import su.afk.yummy.tv.data.videodownload.repository.createAndroidVideoDownloadExportRepository
import su.afk.yummy.tv.data.videodownload.repository.createAndroidVideoDownloadRepository
import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.data.videodownload.cache.DefaultVideoDownloadPlaybackCache
import su.afk.yummy.tv.data.videodownload.cache.LegacyStreamingCachePruner
import su.afk.yummy.tv.data.videodownload.cache.VideoDownloadCacheProvider
import su.afk.yummy.tv.data.videodownload.engine.DownloadIntegrityVerifier
import su.afk.yummy.tv.data.videodownload.engine.VideoDownloadExecutor
import su.afk.yummy.tv.data.videodownload.notification.VideoDownloadNotificationService
import su.afk.yummy.tv.data.videodownload.notification.VideoExportNotificationService
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadExportRepository
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadRepository
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadStreamRefresher
import su.afk.yummy.tv.data.videodownload.strategy.AllohaDownloadStrategy
import su.afk.yummy.tv.data.videodownload.strategy.CvhDownloadStrategy
import su.afk.yummy.tv.data.videodownload.strategy.DownloadPlayerStrategyResolver
import su.afk.yummy.tv.data.videodownload.worker.VideoDownloadAnalytics
import su.afk.yummy.tv.data.videodownload.worker.VideoDownloadWorker
import su.afk.yummy.tv.data.videodownload.worker.VideoExportAnalytics
import su.afk.yummy.tv.data.videodownload.worker.VideoExportWorker
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadStreamRefreshRepository
import su.afk.yummy.tv.feature.videodownload.playback.VideoDownloadPlaybackCache

val featureVideoDownloadDataModule = module {
    single { DefaultVideoDownloadPlaybackCache(cacheProvider = get()) }
    factory { LegacyStreamingCachePruner(cacheProvider = get(), store = get()) }
    single { VideoDownloadCacheProvider(context = get()) }
    factory { DownloadIntegrityVerifier(cacheProvider = get()) }
    single { VideoDownloadExecutor(
            repository = get(),
            cacheProvider = get(),
            analyticsTracker = get(),
            userAgents = get(),
            okHttpClient = get(named("DownloadOkHttp")),
        ) }
    factory { VideoDownloadNotificationService(context = get()) }
    factory { VideoExportNotificationService(context = get()) }
    factory { createAndroidVideoDownloadExportRepository(
            context = get(),
            settingsStore = get(),
            store = get(),
            analytics = get(),
            analyticsTracker = get(),
        ) }
    factory { createAndroidVideoDownloadRepository(
            context = get(),
            store = get(),
            cacheProvider = get(),
            notificationService = get(),
            analytics = get(),
            strategyResolver = get(),
            settings = get(),
        ) }
    factory { createAndroidDownloadStreamRefresher(
            resolvePlayerStream = get(),
            playerSourceRepository = get(),
            prepareDownloadQualities = get(),
            strategyResolver = get(),
        ) }
    factory { AllohaDownloadStrategy() }
    factory { CvhDownloadStrategy() }
    factory { DownloadPlayerStrategyResolver(allohaStrategy = get(), cvhStrategy = get()) }
    single { VideoDownloadAnalytics(tracker = get()) }
    factory<ListenableWorker>(named(VideoDownloadWorker::class.java.name)) { (appContext: Context, params: WorkerParameters) -> VideoDownloadWorker(
            appContext = appContext,
            params = params,
            repository = get(),
            exportRepository = get(),
            streamRefresher = get(),
            strategyResolver = get(),
            cacheProvider = get(),
            executor = get(),
            integrityVerifier = get(),
            notificationService = get(),
            analytics = get(),
            analyticsTracker = get(),
        ) }
    single { VideoExportAnalytics(tracker = get()) }
    factory<ListenableWorker>(named(VideoExportWorker::class.java.name)) { (appContext: Context, params: WorkerParameters) -> VideoExportWorker(
            appContext = appContext,
            params = params,
            downloadRepository = get(),
            exportRepository = get(),
            cacheProvider = get(),
            strategyResolver = get(),
            notificationService = get(),
            analytics = get(),
        ) }
    single<VideoDownloadRepository> { get<DefaultVideoDownloadRepository>() }
    single<VideoDownloadExportRepository> { get<DefaultVideoDownloadExportRepository>() }
    single<VideoDownloadStreamRefreshRepository> { get<DefaultVideoDownloadStreamRefresher>() }
    single<VideoDownloadPlaybackCache> { get<DefaultVideoDownloadPlaybackCache>() }
}
