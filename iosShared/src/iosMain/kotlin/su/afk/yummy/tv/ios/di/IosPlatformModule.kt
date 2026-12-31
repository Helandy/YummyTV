// Синхронная инициализация DI-графа iOS.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.ios.di

import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.StringResource
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogExporter
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogSink
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.error.api.BasicErrorHandler
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.InMemoryRetryStorage
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.platformactions.IosPlatformActions
import su.afk.yummy.tv.core.platformactions.PlatformActions
import su.afk.yummy.tv.core.preferences.interfacelanguage.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.core.utils.kodik.ResolveKodikThumbnailUrlUseCase
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.core.utils.system.StorageInspector
import su.afk.yummy.tv.domain.player.model.PlayerCachePurgeResult
import su.afk.yummy.tv.domain.player.repository.PlayerPlaybackCacheRepository
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.ImageViewNavigator
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.ios.IosBuildInfo
import su.afk.yummy.tv.ios.episodepush.IosEpisodeNotificationService
import su.afk.yummy.tv.ios.episodepush.IosEpisodePushRunner
import su.afk.yummy.tv.ios.outbox.IosPendingMutationSyncScheduler
import su.afk.yummy.tv.ios.system.IosDiagnosticLogStore
import su.afk.yummy.tv.ios.system.IosStorageInspector
import su.afk.yummy.tv.ios.update.IosUpdateEntry
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase
import org.jetbrains.compose.resources.getString as composeGetString

internal fun iosPlatformModule(
    userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
    isDebug: Boolean = false,
): Module = module {
    single<String>(named("appVersionName")) { IosBuildInfo.VERSION_NAME }
    single<Boolean>(named("isDebugBuild")) { isDebug }
    single<CoroutineScope>(named("IoApplicationScope")) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    } onClose { it?.cancel() }
    single<CoroutineScope>(named("DefaultApplicationScope")) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    } onClose { it?.cancel() }

    single<AppClock> {
        object : AppClock {
            override fun nowMillis(): Long = currentEpochMillis()
        }
    }

    single<StringProvider> {
        object : StringProvider {
            override fun getString(resource: StringResource): String = runBlocking { composeGetString(resource) }
            override fun getString(
                resource: StringResource,
                vararg args: Any,
            ): String = runBlocking { composeGetString(resource, *args) }
            override fun get(resId: Int): String = ""
            override fun get(
                resId: Int,
                vararg args: Any,
            ): String = ""
        }
    }

    single { IosDiagnosticLogStore() }
    single<DiagnosticLogSink> { get<IosDiagnosticLogStore>() }
    single<DiagnosticLogExporter> { get<IosDiagnosticLogStore>() }
    single<StorageInspector> { IosStorageInspector() }
    single {
        IosPendingMutationSyncScheduler(
            scope = get(named("IoApplicationScope")),
            flusherProvider = { get<PendingMutationFlusher>() },
            connectivityMonitor = get(),
        )
    } bind PendingMutationSyncScheduler::class
    single { IosEpisodeNotificationService() }
    single {
        IosEpisodePushRunner(
            clock = get(),
            accountSettingsStore = get(),
            settingsStore = get(),
            episodePushSettingsStore = get(),
            getProfileNotifications = get(),
            resolveNotificationAnimeId = get(),
            getRecentlyAiredSchedule = get(),
            observeLibraryNewEpisodeAnimeIds = get(),
            observeWatchedEpisodes = get(),
            selectLibraryEpisodePushes = get(),
            notificationService = get(),
        )
    }

    single<RetryStorage> { InMemoryRetryStorage() }
    single<ErrorHandler> {
        val nav = get<INavigationManager>()
        BasicErrorHandler { error ->
            nav.navigate(CommonScreenDestination.ErrorNavigatorDest(error = error))
        }
    }

    single<DiskCache>(named("IosThumbnailDiskCache")) { createIosThumbnailDiskCache() }

    single<ImageCacheCleaner> {
        val thumbnailDiskCache = get<DiskCache>(named("IosThumbnailDiskCache"))
        object : ImageCacheCleaner {
            override suspend fun clear() = withContext(Dispatchers.IO) {
                val loader = SingletonImageLoader.get(PlatformContext.INSTANCE)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
                thumbnailDiskCache.clear()
            }
        }
    }

    single<AppInterfaceLanguagePreferences> {
        object : AppInterfaceLanguagePreferences {
            private val prefKey = "yummytv.interface_language"
            override val selectedLanguage: AppInterfaceLanguage
                get() = AppInterfaceLanguage.fromPreferenceValue(userDefaults.stringForKey(prefKey))

            override fun select(language: AppInterfaceLanguage) {
                userDefaults.setObject(language.name, forKey = prefKey)
                val tag = language.languageTag
                if (tag != null) {
                    NSUserDefaults.standardUserDefaults.setObject(listOf(tag), forKey = "AppleLanguages")
                } else {
                    NSUserDefaults.standardUserDefaults.removeObjectForKey("AppleLanguages")
                }
            }
        }
    }

    single {
        YaniMirrorFallback(
            staticMirrorSources = getAll<StaticMirrorYaniMirrorSource>().toSet(),
            staticMirrorCatalogSearchSources = getAll<StaticMirrorCatalogSearchSource>().toSet(),
            settingsStore = get(),
        )
    }

    single {
        ResolveKodikThumbnailUrlUseCase(
            httpClient = get(),
            scope = get(named("IoApplicationScope")),
            userAgents = get(),
            clock = get(),
        )
    }

    single {
        KodikThumbnailCacheIO(
            diskCache = get(named("IosThumbnailDiskCache")),
            httpClient = get(named("ImageHttpClient")),
        )
    }

    factory { FindSourceAvailabilityUseCase(repository = get()) }

    single<PlatformActions> { IosPlatformActions() }
    single<IImageViewNavigator> { ImageViewNavigator() }
    factory<IErrorScreenEntry> { IosErrorScreenEntry(retryStorage = get()) }
    factory<IImageViewEntry> { IosImageViewEntry() }
    factory<IUpdateEntry> {
        IosUpdateEntry(
            platformActions = get(),
            analyticsTracker = get(),
            getAppReleaseHistory = get(),
            settingsStore = get(),
            versionName = get(named("appVersionName")),
        )
    }

    // AVPlayer не использует SimpleCache — очистка кэша плеера на iOS no-op.
    single<PlayerPlaybackCacheRepository> { IosNoOpPlayerPlaybackCacheRepository }
}

private object IosNoOpPlayerPlaybackCacheRepository : PlayerPlaybackCacheRepository {
    override suspend fun purge(): PlayerCachePurgeResult = PlayerCachePurgeResult(entries = 0, bytes = 0L)
}

@OptIn(ExperimentalForeignApi::class)
private fun createIosThumbnailDiskCache(): DiskCache {
    val cacheRoot = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path ?: "/tmp"
    return DiskCache.Builder()
        .directory("$cacheRoot/kodik_thumbnails".toPath())
        .maxSizeBytes(15L * 1024L * 1024L)
        .build()
}
