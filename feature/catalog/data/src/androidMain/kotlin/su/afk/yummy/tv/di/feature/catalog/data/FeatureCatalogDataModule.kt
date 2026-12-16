package su.afk.yummy.tv.di.feature.catalog.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.catalog.di.CatalogDataModule
import su.afk.yummy.tv.data.catalog.network.YaniSearchApi
import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchRepository

val featureCatalogDataModule = module {
    single<YaniSearchApi> { CatalogDataModule.provideYaniSearchApi(clientProvider = get(), fallback = get()) }
    single<SearchRepository> { CatalogDataModule.provideSearchRepository(
            api = get(),
            searchStorage = get(),
            settingsStore = get(),
        ) }
    single<SearchHistoryRepository> { CatalogDataModule.provideSearchHistoryRepository(context = get()) }
}
