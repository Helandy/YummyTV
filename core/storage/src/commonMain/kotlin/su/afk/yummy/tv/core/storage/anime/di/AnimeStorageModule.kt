package su.afk.yummy.tv.core.storage.anime.di

import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorageStore
import su.afk.yummy.tv.core.storage.db.AppDatabase

object AnimeStorageModule {

    internal fun provideAnimeStorageStore(db: AppDatabase): AnimeStorageStore =
        AnimeStorageStore(db.animeStorageDao())

    internal fun provideAnimeStorage(store: AnimeStorageStore): AnimeStorage = store
}
