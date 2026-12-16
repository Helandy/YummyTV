package su.afk.yummy.tv.di.feature.library.data

import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.library.network.YaniWatchHistoryApi
import su.afk.yummy.tv.data.library.repository.DefaultLibraryRepository
import su.afk.yummy.tv.data.library.repository.YaniWatchHistoryRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.repository.WatchHistoryRepository

fun desktopLibraryDataModule(): Module = module {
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
