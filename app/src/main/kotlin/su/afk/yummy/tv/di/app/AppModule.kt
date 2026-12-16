package su.afk.yummy.tv.di.app

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.android.cast.CastAnalytics
import su.afk.yummy.tv.android.cast.CastInitializer
import su.afk.yummy.tv.android.di.AppVersionModule
import su.afk.yummy.tv.android.episodepush.LibraryEpisodePushWorker
import su.afk.yummy.tv.android.episodepush.NewEpisodePushNotificationService
import su.afk.yummy.tv.android.episodepush.NewEpisodePushScheduler
import su.afk.yummy.tv.android.episodepush.NewEpisodePushWorker
import su.afk.yummy.tv.android.image.CoilImageCacheCleaner
import su.afk.yummy.tv.android.image.CoilImageLoaderInstaller
import su.afk.yummy.tv.android.image.ImageFormatAnalytics
import su.afk.yummy.tv.android.image.ImageFormatProbe
import su.afk.yummy.tv.android.lifecycle.OnlineStatusCoordinator
import su.afk.yummy.tv.android.outbox.AndroidPendingMutationSyncScheduler
import su.afk.yummy.tv.android.outbox.PendingMutationFlushRunner
import su.afk.yummy.tv.android.outbox.PendingMutationOnlineFlusher
import su.afk.yummy.tv.android.outbox.PendingMutationSyncWorker
import su.afk.yummy.tv.android.prefetch.DetailsPrefetchScheduler
import su.afk.yummy.tv.android.prefetch.DetailsPrefetchWorker
import su.afk.yummy.tv.android.seasonal.SeasonalAppIconSwitcher
import su.afk.yummy.tv.android.shortcuts.AppShortcutsPublisher
import su.afk.yummy.tv.android.startup.AppStartupMaintenanceRunner
import su.afk.yummy.tv.android.startup.AppStartupRunner
import su.afk.yummy.tv.android.startup.BackgroundWorkStarter
import su.afk.yummy.tv.android.startup.RemoteConfigInitializer
import su.afk.yummy.tv.android.startup.WatchedEpisodeRuleSync
import su.afk.yummy.tv.android.startup.metrics.StartupAnalytics
import su.afk.yummy.tv.android.startup.metrics.StartupMetricsTracker
import su.afk.yummy.tv.android.widget.ContinueWatchingWidgetUpdater
import su.afk.yummy.tv.android.widget.GlanceHomeScreenWidgetRefresher
import su.afk.yummy.tv.core.common.widget.HomeScreenWidgetRefresher
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.model.settings.ImageFormatSupport
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner

val appModule = module {
    factory { CastAnalytics(tracker = get()) }
    single { CastInitializer(context = get(), castAnalytics = get()) }
    factory<ListenableWorker>(named(LibraryEpisodePushWorker::class.java.name)) { (appContext: Context, params: WorkerParameters) -> LibraryEpisodePushWorker(
            appContext = appContext,
            params = params,
            settingsStore = get(),
            episodePushSettingsStore = get(),
            getRecentlyAiredSchedule = get(),
            observeLibraryNewEpisodeAnimeIds = get(),
            observeWatchedEpisodes = get(),
            selectLibraryEpisodePushes = get(),
            notificationService = get(),
        ) }
    factory { NewEpisodePushNotificationService(context = get()) }
    single { NewEpisodePushScheduler(context = get(), observeAccountSession = get()) }
    factory<ListenableWorker>(named(NewEpisodePushWorker::class.java.name)) { (appContext: Context, params: WorkerParameters) -> NewEpisodePushWorker(
            appContext = appContext,
            params = params,
            accountSettingsStore = get(),
            episodePushSettingsStore = get(),
            getProfileNotifications = get(),
            resolveNotificationAnimeId = get(),
            notificationService = get(),
            widgetRefresher = get(),
        ) }
    single { CoilImageCacheCleaner(context = get()) }
    single { CoilImageLoaderInstaller(
            context = get(),
            okHttpClient = get(),
            interfaceModePreferences = get(),
            episodeThumbnailResolver = get(),
            kodikThumbnailCacheIO = get(),
            logRecordingSettings = get(),
        ) }
    factory { ImageFormatAnalytics(tracker = get()) }
    single { ImageFormatProbe(context = get()) }
    single { OnlineStatusCoordinator(
            deviceHashProvider = get(),
            observeAccountSession = get(),
            updateOnlineStatus = get(),
            analyticsTracker = get(),
            scope = get(named("DefaultApplicationScope")),
        ) }
    single { AndroidPendingMutationSyncScheduler(context = get()) }
    single { PendingMutationFlushRunner(
            outbox = get(),
            settings = get(),
            saveVideoWatchProgress = get(),
            removeWatchedVideos = get(),
            setAnimeList = get(),
            removeAnimeList = get(),
            setAnimeFavorite = get(),
            setAnimeRating = get(),
            deleteAnimeRating = get(),
            voteReview = get(),
        ) }
    single { PendingMutationOnlineFlusher(
            connectivity = get(),
            scheduler = get(),
            accounts = get(),
            scope = get(named("DefaultApplicationScope")),
        ) }
    factory<ListenableWorker>(named(PendingMutationSyncWorker::class.java.name)) { (appContext: Context, params: WorkerParameters) -> PendingMutationSyncWorker(
            appContext = appContext,
            params = params,
            flushRunner = get(),
        ) }
    single { DetailsPrefetchScheduler(context = get()) }
    factory<ListenableWorker>(named(DetailsPrefetchWorker::class.java.name)) { (appContext: Context, params: WorkerParameters) -> DetailsPrefetchWorker(
            appContext = appContext,
            params = params,
            settingsStore = get(),
            observeContinueWatching = get(),
            observeLibraryNewEpisodeAnimeIds = get(),
            getAnimeDetails = get(),
        ) }
    single { SeasonalAppIconSwitcher(
            context = get(),
            settingsStore = get(),
            appClock = get(),
            scope = get(named("DefaultApplicationScope")),
        ) }
    factory { AppShortcutsPublisher(context = get(), observeContinueWatching = get()) }
    single { AppStartupMaintenanceRunner(
            context = get(),
            settingsStore = get(),
            legacyStreamingCachePruner = get(),
            storageCleanupStore = get(),
            yaniContactTracker = get(),
            imageFormatSupport = get(),
            imageFormatAnalytics = get(),
            scope = get(named("DefaultApplicationScope")),
        ) }
    single { AppStartupRunner(
            context = get(),
            analyticsInitializer = get(),
            remoteConfigInitializer = get(),
            castInitializer = get(),
            coilImageLoaderInstaller = get(),
            watchedEpisodeRuleSync = get(),
            onlineStatusCoordinator = get(),
            featureToggleRefreshCoordinator = get(),
            backgroundWorkStarter = get(),
            startupMaintenanceRunner = get(),
            seasonalAppIconSwitcher = get(),
            posterMirrorFallbackInitializers = getAll<PosterMirrorFallbackInitializer>().toSet(),
        ) }
    single { BackgroundWorkStarter(
            trustedAppClock = get(),
            homeFeedRefreshScheduler = get(),
            newEpisodePushScheduler = get(),
            detailsPrefetchScheduler = get(),
            pendingMutationSyncScheduler = get(),
            pendingMutationOnlineFlusher = get(),
            scope = get(named("DefaultApplicationScope")),
        ) }
    single { RemoteConfigInitializer(
            context = get(),
            featureToggleInitializer = get(),
            featureToggleProvider = get(),
            yaniApiConfig = get(),
        ) }
    single { WatchedEpisodeRuleSync(settingsStore = get(), scope = get(named("DefaultApplicationScope"))) }
    factory { StartupAnalytics(tracker = get()) }
    single { StartupMetricsTracker(context = get(), analytics = get(), interfaceModePreferences = get()) }
    factory { ContinueWatchingWidgetUpdater(context = get(), observeContinueWatching = get()) }
    factory { GlanceHomeScreenWidgetRefresher(context = get()) }
    factory<String>(named("appVersionName")) { AppVersionModule.provideVersionName(context = get()) }
    factory<ImageCacheCleaner> { get<CoilImageCacheCleaner>() }
    factory<ImageFormatSupport> { get<ImageFormatProbe>() }
    single<PendingMutationSyncScheduler> { get<AndroidPendingMutationSyncScheduler>() }
    single<PendingMutationFlusher> { get<PendingMutationFlushRunner>() }
    factory<HomeScreenWidgetRefresher> { get<GlanceHomeScreenWidgetRefresher>() }
}
