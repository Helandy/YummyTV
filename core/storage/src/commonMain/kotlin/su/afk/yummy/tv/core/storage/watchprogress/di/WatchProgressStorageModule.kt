package su.afk.yummy.tv.core.storage.watchprogress.di

import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStore

object WatchProgressStorageModule {

    internal fun provideWatchProgressStore(
        db: AppDatabase,
        settings: YaniAccountSettingsStore,
    ): WatchProgressStore = WatchProgressStore(db.watchProgressDao(), settings.yaniUserId)

    internal fun provideWatchProgressStorage(store: WatchProgressStore): WatchProgressStorage = store
}
