package su.afk.yummy.tv.core.storage.videodownload.di

import su.afk.yummy.tv.core.storage.db.AppDatabase
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStore

object VideoDownloadStorageModule {

    internal fun provideVideoDownloadStore(db: AppDatabase): VideoDownloadStore =
        VideoDownloadStore(db.videoDownloadDao())

    internal fun provideVideoDownloadStorage(store: VideoDownloadStore): VideoDownloadStorage =
        store
}
