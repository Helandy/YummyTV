package su.afk.yummy.tv.di.core.storage

import kotlinx.coroutines.flow.first
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.AccountStorageStore
import su.afk.yummy.tv.core.storage.account.di.AccountStorageModule
import su.afk.yummy.tv.core.storage.allohatrack.AllohaTrackPreferenceStorage
import su.afk.yummy.tv.core.storage.allohatrack.AllohaTrackPreferenceStore
import su.afk.yummy.tv.core.storage.allohatrack.di.AllohaTrackPreferenceStorageModule
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorageStore
import su.afk.yummy.tv.core.storage.anime.di.AnimeStorageModule
import su.afk.yummy.tv.core.storage.collection.CollectionStorage
import su.afk.yummy.tv.core.storage.collection.CollectionStorageStore
import su.afk.yummy.tv.core.storage.collection.di.CollectionStorageModule
import su.afk.yummy.tv.core.storage.comments.CommentsStorage
import su.afk.yummy.tv.core.storage.comments.CommentsStorageStore
import su.afk.yummy.tv.core.storage.comments.di.CommentsStorageModule
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.di.StorageModule
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStore
import su.afk.yummy.tv.core.storage.document.UserScopedCache
import su.afk.yummy.tv.core.storage.document.di.DocumentStorageModule
import su.afk.yummy.tv.core.storage.guest.GuestLocalDataStorage
import su.afk.yummy.tv.core.storage.guest.GuestLocalDataStore
import su.afk.yummy.tv.core.storage.guest.di.GuestLocalDataStorageModule
import su.afk.yummy.tv.core.storage.home.HomeFeedStorage
import su.afk.yummy.tv.core.storage.home.HomeFeedStore
import su.afk.yummy.tv.core.storage.home.di.HomeStorageModule
import su.afk.yummy.tv.core.storage.library.LibraryStorage
import su.afk.yummy.tv.core.storage.library.LibraryStore
import su.afk.yummy.tv.core.storage.library.di.LibraryStorageModule
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanupStore
import su.afk.yummy.tv.core.storage.maintenance.di.MaintenanceStorageModule
import su.afk.yummy.tv.core.storage.outbox.PendingMutationOutbox
import su.afk.yummy.tv.core.storage.outbox.PendingMutationStore
import su.afk.yummy.tv.core.storage.outbox.di.PendingMutationStorageModule
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStorage
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStore
import su.afk.yummy.tv.core.storage.schedule.di.ScheduleStorageModule
import su.afk.yummy.tv.core.storage.search.SearchStorage
import su.afk.yummy.tv.core.storage.search.SearchStorageStore
import su.afk.yummy.tv.core.storage.search.di.SearchStorageModule
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStore
import su.afk.yummy.tv.core.storage.videodownload.di.VideoDownloadStorageModule
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterStorage
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterStore
import su.afk.yummy.tv.core.storage.watchlater.di.WatchLaterStorageModule
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStore
import su.afk.yummy.tv.core.storage.watchprogress.di.WatchProgressStorageModule

val coreStorageModule = module {
    factory {
        val settings = get<YaniAccountSettingsStore>()
        UserScopedCache(
            cache = get(),
            owner = { settings.yaniUserId.first() },
            languageCode = { settings.yaniContentLanguage.first().apiCode },
        )
    }
    single<AccountStorageStore> { AccountStorageModule.provideAccountStorageStore(db = get()) }
    single<AccountStorage> { AccountStorageModule.provideAccountStorage(store = get()) }
    single<AllohaTrackPreferenceStore> {
        AllohaTrackPreferenceStorageModule.provideAllohaTrackPreferenceStore(
            db = get(),
        )
    }
    single<AllohaTrackPreferenceStorage> {
        AllohaTrackPreferenceStorageModule.provideAllohaTrackPreferenceStorage(
            store = get(),
        )
    }
    single<AnimeStorageStore> { AnimeStorageModule.provideAnimeStorageStore(db = get()) }
    single<AnimeStorage> { AnimeStorageModule.provideAnimeStorage(store = get()) }
    single<CollectionStorageStore> { CollectionStorageModule.provideCollectionStorageStore(db = get()) }
    single<CollectionStorage> { CollectionStorageModule.provideCollectionStorage(store = get()) }
    single<CommentsStorageStore> { CommentsStorageModule.provideCommentsStorageStore(db = get()) }
    single<CommentsStorage> { CommentsStorageModule.provideCommentsStorage(store = get()) }
    single<AppDatabase> { StorageModule.provideAppDatabase(context = get(), settings = get(), auth = get()) }
    single<DocumentCacheStore> { DocumentStorageModule.provideDocumentCacheStore(db = get()) }
    single<DocumentCacheStorage> { DocumentStorageModule.provideDocumentCacheStorage(store = get()) }
    single<GuestLocalDataStore> { GuestLocalDataStorageModule.provideGuestLocalDataStore(db = get()) }
    single<GuestLocalDataStorage> { GuestLocalDataStorageModule.provideGuestLocalDataStorage(store = get()) }
    single<HomeFeedStore> { HomeStorageModule.provideHomeFeedStore(db = get()) }
    single<HomeFeedStorage> { HomeStorageModule.provideHomeFeedStorage(store = get()) }
    single<LibraryStore> { LibraryStorageModule.provideLibraryStore(db = get(), settings = get()) }
    single<LibraryStorage> { LibraryStorageModule.provideLibraryStorage(store = get()) }
    single<StorageCleanupStore> { MaintenanceStorageModule.provideStorageCleanupStore(db = get()) }
    single<StorageCleanup> { MaintenanceStorageModule.provideStorageCleanup(store = get()) }
    single<PendingMutationStore> {
        PendingMutationStorageModule.providePendingMutationStore(
            db = get(),
            settings = get(),
        )
    }
    single<PendingMutationOutbox> { PendingMutationStorageModule.providePendingMutationOutbox(store = get()) }
    single<PendingMutationQueue> {
        PendingMutationStorageModule.providePendingMutationQueue(
            outbox = get(),
            scheduler = get(),
        )
    }
    single<AnimeScheduleStore> { ScheduleStorageModule.provideAnimeScheduleStore(db = get()) }
    single<AnimeScheduleStorage> { ScheduleStorageModule.provideAnimeScheduleStorage(store = get()) }
    single<SearchStorageStore> { SearchStorageModule.provideSearchStorageStore(db = get()) }
    single<SearchStorage> { SearchStorageModule.provideSearchStorage(store = get()) }
    single<VideoDownloadStore> { VideoDownloadStorageModule.provideVideoDownloadStore(db = get()) }
    single<VideoDownloadStorage> { VideoDownloadStorageModule.provideVideoDownloadStorage(store = get()) }
    single<WatchLaterStore> { WatchLaterStorageModule.provideWatchLaterStore(db = get(), settings = get()) }
    single<WatchLaterStorage> { WatchLaterStorageModule.provideWatchLaterStorage(store = get()) }
    single<WatchProgressStore> { WatchProgressStorageModule.provideWatchProgressStore(db = get(), settings = get()) }
    single<WatchProgressStorage> { WatchProgressStorageModule.provideWatchProgressStorage(store = get()) }
}
