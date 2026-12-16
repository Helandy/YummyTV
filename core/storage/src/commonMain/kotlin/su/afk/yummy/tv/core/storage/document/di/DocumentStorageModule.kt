package su.afk.yummy.tv.core.storage.document.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStore

object DocumentStorageModule {

    internal fun provideDocumentCacheStore(db: AppDatabase): DocumentCacheStore =
        DocumentCacheStore(db.documentCacheDao())

    internal fun provideDocumentCacheStorage(store: DocumentCacheStore): DocumentCacheStorage =
        store
}
