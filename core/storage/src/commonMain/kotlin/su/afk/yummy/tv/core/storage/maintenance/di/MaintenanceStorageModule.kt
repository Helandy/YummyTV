package su.afk.yummy.tv.core.storage.maintenance.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanupStore

object MaintenanceStorageModule {

    internal fun provideStorageCleanupStore(db: AppDatabase): StorageCleanupStore =
        StorageCleanupStore(db.storageCleanupDao())

    internal fun provideStorageCleanup(store: StorageCleanupStore): StorageCleanup = store
}
