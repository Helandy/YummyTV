package su.afk.yummy.tv.core.storage.schedule.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStorage
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStore

object ScheduleStorageModule {

    internal fun provideAnimeScheduleStore(db: AppDatabase): AnimeScheduleStore =
        AnimeScheduleStore(db.animeScheduleDao())

    internal fun provideAnimeScheduleStorage(store: AnimeScheduleStore): AnimeScheduleStorage =
        store
}
