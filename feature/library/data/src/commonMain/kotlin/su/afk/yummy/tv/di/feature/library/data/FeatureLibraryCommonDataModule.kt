package su.afk.yummy.tv.di.feature.library.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.library.network.YaniListTransferApi
import su.afk.yummy.tv.data.library.network.YaniWatchHistoryApi
import su.afk.yummy.tv.data.library.repository.DefaultAnimeListTransferRepository
import su.afk.yummy.tv.data.library.repository.DefaultGuestDataTransferRepository
import su.afk.yummy.tv.data.library.repository.DefaultLibraryRepository
import su.afk.yummy.tv.data.library.repository.YaniWatchHistoryRepository
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository
import su.afk.yummy.tv.domain.library.repository.GuestDataTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.repository.WatchHistoryRepository

val featureLibraryCommonDataModule = module {
    factory { YaniListTransferApi(clientProvider = get<YaniClientProvider>()::get) }
    factory {
        DefaultAnimeListTransferRepository(
            files = get(),
            api = get(),
            settingsStore = get(),
            libraryStorage = get(),
            watchProgressStorage = get(),
            clock = get(),
        )
    }
    single<AnimeListTransferRepository> { get<DefaultAnimeListTransferRepository>() }
    single<GuestDataTransferRepository> { DefaultGuestDataTransferRepository(storage = get()) }
    single<LibraryRepository> { DefaultLibraryRepository(store = get()) }
    factory {
        val clientProvider = get<YaniClientProvider>()
        YaniWatchHistoryApi(
            clientProvider = clientProvider::get,
            documentCache = get(),
            settingsStore = get(),
        )
    }
    single<WatchHistoryRepository> { YaniWatchHistoryRepository(api = get()) }
}
