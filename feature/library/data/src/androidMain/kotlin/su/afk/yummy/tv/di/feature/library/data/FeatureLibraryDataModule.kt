package su.afk.yummy.tv.di.feature.library.data

import su.afk.yummy.tv.data.library.repository.AndroidAnimeListFiles
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import org.koin.dsl.module
import su.afk.yummy.tv.data.library.di.LibraryDataModule
import su.afk.yummy.tv.data.library.network.YaniListTransferApi
import su.afk.yummy.tv.data.library.network.YaniWatchHistoryApi
import su.afk.yummy.tv.data.library.repository.DefaultAnimeListTransferRepository
import su.afk.yummy.tv.data.library.repository.YaniWatchHistoryRepository
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.repository.WatchHistoryRepository

val featureLibraryDataModule = module {
    factory { YaniListTransferApi(clientProvider = get<YaniHttpClientProvider>()::get) }
    factory { YaniWatchHistoryApi(clientProvider = get<YaniHttpClientProvider>()::get, documentCache = get(), settingsStore = get()) }
    factory { DefaultAnimeListTransferRepository(
            files = AndroidAnimeListFiles(get()),
            api = get(),
            settingsStore = get(),
            libraryStorage = get(),
            watchProgressStorage = get(),
            clock = get(),
        ) }
    factory { YaniWatchHistoryRepository(api = get()) }
    single<LibraryRepository> { LibraryDataModule.provideLibraryRepository(store = get()) }
    single<WatchHistoryRepository> { LibraryDataModule.provideWatchHistoryRepository(impl = get()) }
    single<AnimeListTransferRepository> { LibraryDataModule.provideAnimeListTransferRepository(impl = get()) }
}
