package su.afk.yummy.tv.di.feature.library.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.data.library.network.YaniListTransferApi
import su.afk.yummy.tv.data.library.repository.AndroidAnimeListFiles
import su.afk.yummy.tv.data.library.repository.DefaultAnimeListTransferRepository
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository

val featureLibraryDataModule = module {
    factory { YaniListTransferApi(clientProvider = get<YaniHttpClientProvider>()::get) }
    includes(featureLibraryCommonDataModule)
    factory { DefaultAnimeListTransferRepository(
            files = AndroidAnimeListFiles(get()),
            api = get(),
            settingsStore = get(),
            libraryStorage = get(),
            watchProgressStorage = get(),
            clock = get(),
        ) }
    single<AnimeListTransferRepository> { get<DefaultAnimeListTransferRepository>() }
}
