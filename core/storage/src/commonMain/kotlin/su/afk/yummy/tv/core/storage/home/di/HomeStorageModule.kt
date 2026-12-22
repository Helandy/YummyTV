package su.afk.yummy.tv.core.storage.home.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.home.HomeFeedStorage
import su.afk.yummy.tv.core.storage.home.HomeFeedStore

object HomeStorageModule {

    internal fun provideHomeFeedStore(db: AppDatabase): HomeFeedStore =
        HomeFeedStore(db.homeFeedDao())

    internal fun provideHomeFeedStorage(store: HomeFeedStore): HomeFeedStorage = store
}
