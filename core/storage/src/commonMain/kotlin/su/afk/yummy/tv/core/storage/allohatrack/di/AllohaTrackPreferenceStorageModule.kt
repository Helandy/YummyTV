package su.afk.yummy.tv.core.storage.allohatrack.di

import su.afk.yummy.tv.core.storage.allohatrack.AllohaTrackPreferenceStorage
import su.afk.yummy.tv.core.storage.allohatrack.AllohaTrackPreferenceStore
import su.afk.yummy.tv.core.storage.db.AppDatabase

object AllohaTrackPreferenceStorageModule {

    internal fun provideAllohaTrackPreferenceStore(db: AppDatabase): AllohaTrackPreferenceStore =
        AllohaTrackPreferenceStore(db.allohaTrackPreferenceDao())

    internal fun provideAllohaTrackPreferenceStorage(
        store: AllohaTrackPreferenceStore,
    ): AllohaTrackPreferenceStorage = store
}
