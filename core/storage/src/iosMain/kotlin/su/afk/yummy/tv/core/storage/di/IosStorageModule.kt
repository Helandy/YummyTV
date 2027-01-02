package su.afk.yummy.tv.core.storage.di

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.di.AccountStorageModule
import su.afk.yummy.tv.core.storage.allohatrack.AllohaTrackPreferenceStorage
import su.afk.yummy.tv.core.storage.allohatrack.di.AllohaTrackPreferenceStorageModule
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.di.AnimeStorageModule
import su.afk.yummy.tv.core.storage.collection.CollectionStorage
import su.afk.yummy.tv.core.storage.collection.di.CollectionStorageModule
import su.afk.yummy.tv.core.storage.comments.CommentsStorage
import su.afk.yummy.tv.core.storage.comments.di.CommentsStorageModule
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.db.migrations.MIGRATION_72_73
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.UserScopedCache
import su.afk.yummy.tv.core.storage.document.di.DocumentStorageModule
import su.afk.yummy.tv.core.storage.guest.GuestLocalDataStorage
import su.afk.yummy.tv.core.storage.guest.di.GuestLocalDataStorageModule
import su.afk.yummy.tv.core.storage.home.HomeFeedStorage
import su.afk.yummy.tv.core.storage.home.di.HomeStorageModule
import su.afk.yummy.tv.core.storage.library.LibraryStorage
import su.afk.yummy.tv.core.storage.library.di.LibraryStorageModule
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.storage.maintenance.di.MaintenanceStorageModule
import su.afk.yummy.tv.core.storage.outbox.PendingMutationOutbox
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.storage.outbox.di.PendingMutationStorageModule
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStorage
import su.afk.yummy.tv.core.storage.schedule.di.ScheduleStorageModule
import su.afk.yummy.tv.core.storage.search.SearchStorage
import su.afk.yummy.tv.core.storage.search.di.SearchStorageModule
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.core.storage.videodownload.di.VideoDownloadStorageModule
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterStorage
import su.afk.yummy.tv.core.storage.watchlater.di.WatchLaterStorageModule
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.core.storage.watchprogress.di.WatchProgressStorageModule

object IosStorageModule {
    fun createAppDatabase(dbPath: String = defaultIosDatabasePath()): AppDatabase =
        Room.databaseBuilder<AppDatabase>(name = dbPath)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addMigrations(MIGRATION_72_73)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

    @OptIn(ExperimentalForeignApi::class)
    fun defaultIosDatabasePath(): String {
        val documentsDir = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )?.path ?: error("Не удалось определить каталог Documents для БД iOS")
        return "$documentsDir/yummy_cache.db"
    }
}

fun iosStorageModule(
    dbPath: String = IosStorageModule.defaultIosDatabasePath(),
    includeDefaultMutationScheduler: Boolean = true,
): Module = module {
    single { IosStorageModule.createAppDatabase(dbPath) }
    single<StorageCleanup> { MaintenanceStorageModule.provideStorageCleanupStore(get()) }
    single { ScheduleStorageModule.provideAnimeScheduleStore(get()) }
    single<AnimeScheduleStorage> { ScheduleStorageModule.provideAnimeScheduleStorage(get()) }
    single { LibraryStorageModule.provideLibraryStore(get(), get()) }
    single<LibraryStorage> { LibraryStorageModule.provideLibraryStorage(get()) }
    single { SearchStorageModule.provideSearchStorageStore(get()) }
    single<SearchStorage> { SearchStorageModule.provideSearchStorage(get()) }
    single { HomeStorageModule.provideHomeFeedStore(get()) }
    single<HomeFeedStorage> { HomeStorageModule.provideHomeFeedStorage(get()) }
    single { AnimeStorageModule.provideAnimeStorageStore(get()) }
    single<AnimeStorage> { AnimeStorageModule.provideAnimeStorage(get()) }
    single { WatchProgressStorageModule.provideWatchProgressStore(get(), get()) }
    single<WatchProgressStorage> { WatchProgressStorageModule.provideWatchProgressStorage(get()) }
    single { AllohaTrackPreferenceStorageModule.provideAllohaTrackPreferenceStore(get()) }
    single<AllohaTrackPreferenceStorage> {
        AllohaTrackPreferenceStorageModule.provideAllohaTrackPreferenceStorage(get())
    }
    single { DocumentStorageModule.provideDocumentCacheStore(get()) }
    single<DocumentCacheStorage> { DocumentStorageModule.provideDocumentCacheStorage(get()) }
    single { GuestLocalDataStorageModule.provideGuestLocalDataStore(get()) }
    single<GuestLocalDataStorage> { GuestLocalDataStorageModule.provideGuestLocalDataStorage(get()) }
    factory {
        val settings = get<YaniAccountSettingsStore>()
        UserScopedCache(
            cache = get(),
            owner = { settings.yaniUserId.first() },
            languageCode = { settings.yaniContentLanguage.first().apiCode },
        )
    }
    single { AccountStorageModule.provideAccountStorageStore(get()) }
    single<AccountStorage> { AccountStorageModule.provideAccountStorage(get()) }
    single { CommentsStorageModule.provideCommentsStorageStore(get()) }
    single<CommentsStorage> { CommentsStorageModule.provideCommentsStorage(get()) }
    single { CollectionStorageModule.provideCollectionStorageStore(get()) }
    single<CollectionStorage> { CollectionStorageModule.provideCollectionStorage(get()) }
    single { WatchLaterStorageModule.provideWatchLaterStore(get(), get()) }
    single<WatchLaterStorage> { WatchLaterStorageModule.provideWatchLaterStorage(get()) }
    single { VideoDownloadStorageModule.provideVideoDownloadStore(get()) }
    single<VideoDownloadStorage> { VideoDownloadStorageModule.provideVideoDownloadStorage(get()) }
    if (includeDefaultMutationScheduler) {
        single<PendingMutationSyncScheduler> {
            object : PendingMutationSyncScheduler {
                override fun scheduleFlush() = Unit
            }
        }
    }
    single { PendingMutationStorageModule.providePendingMutationStore(get(), get()) }
    single<PendingMutationOutbox> { PendingMutationStorageModule.providePendingMutationOutbox(get()) }
    single<PendingMutationQueue> { PendingMutationStorageModule.providePendingMutationQueue(get(), get()) }
}
