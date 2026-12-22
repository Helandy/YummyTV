package su.afk.yummy.tv.core.storage.search.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.search.SearchStorage
import su.afk.yummy.tv.core.storage.search.SearchStorageStore

object SearchStorageModule {

    internal fun provideSearchStorageStore(db: AppDatabase): SearchStorageStore =
        SearchStorageStore(db.searchStorageDao())

    internal fun provideSearchStorage(store: SearchStorageStore): SearchStorage = store
}
