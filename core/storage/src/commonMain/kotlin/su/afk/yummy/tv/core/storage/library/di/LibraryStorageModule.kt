package su.afk.yummy.tv.core.storage.library.di

import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.library.LibraryStorage
import su.afk.yummy.tv.core.storage.library.LibraryStore

object LibraryStorageModule {

    internal fun provideLibraryStore(
        db: AppDatabase,
        settings: YaniAccountSettingsStore,
    ): LibraryStore = LibraryStore(db.libraryDao(), settings.yaniUserId)

    internal fun provideLibraryStorage(store: LibraryStore): LibraryStorage = store
}
