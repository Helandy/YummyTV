package su.afk.yummy.tv.core.storage.watchlater.di

import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterStorage
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterStore

object WatchLaterStorageModule {

    internal fun provideWatchLaterStore(
        db: AppDatabase,
        settings: YaniAccountSettingsStore,
    ): WatchLaterStore = WatchLaterStore(db.watchLaterDao(), settings.yaniUserId)

    internal fun provideWatchLaterStorage(store: WatchLaterStore): WatchLaterStorage = store
}
