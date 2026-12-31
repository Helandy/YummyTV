package su.afk.yummy.tv.core.storage.guest.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.guest.GuestLocalDataStorage
import su.afk.yummy.tv.core.storage.guest.GuestLocalDataStore

object GuestLocalDataStorageModule {

    internal fun provideGuestLocalDataStore(db: AppDatabase): GuestLocalDataStore =
        GuestLocalDataStore(
            libraryDao = db.libraryDao(),
            watchProgressDao = db.watchProgressDao(),
            watchLaterDao = db.watchLaterDao(),
        )

    internal fun provideGuestLocalDataStorage(store: GuestLocalDataStore): GuestLocalDataStorage =
        store
}
