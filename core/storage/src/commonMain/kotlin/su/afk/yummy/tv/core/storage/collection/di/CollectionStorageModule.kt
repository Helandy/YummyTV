package su.afk.yummy.tv.core.storage.collection.di

import su.afk.yummy.tv.core.storage.collection.CollectionStorage
import su.afk.yummy.tv.core.storage.collection.CollectionStorageStore
import su.afk.yummy.tv.core.storage.db.AppDatabase

object CollectionStorageModule {

    internal fun provideCollectionStorageStore(db: AppDatabase): CollectionStorageStore =
        CollectionStorageStore(db.collectionStorageDao())

    internal fun provideCollectionStorage(store: CollectionStorageStore): CollectionStorage = store
}
