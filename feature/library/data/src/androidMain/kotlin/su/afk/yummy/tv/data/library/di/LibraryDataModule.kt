package su.afk.yummy.tv.data.library.di

import su.afk.yummy.tv.core.storage.library.LibraryStorage
import su.afk.yummy.tv.data.library.repository.DefaultAnimeListTransferRepository
import su.afk.yummy.tv.data.library.repository.DefaultLibraryRepository
import su.afk.yummy.tv.data.library.repository.YaniWatchHistoryRepository
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.repository.WatchHistoryRepository

object LibraryDataModule {

    fun provideLibraryRepository(store: LibraryStorage): LibraryRepository =
        DefaultLibraryRepository(store)

    fun provideWatchHistoryRepository(impl: YaniWatchHistoryRepository): WatchHistoryRepository =
        impl

    fun provideAnimeListTransferRepository(
        impl: DefaultAnimeListTransferRepository,
    ): AnimeListTransferRepository = impl
}
