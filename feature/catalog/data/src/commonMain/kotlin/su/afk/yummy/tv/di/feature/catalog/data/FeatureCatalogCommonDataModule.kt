package su.afk.yummy.tv.di.feature.catalog.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.koin.core.scope.Scope
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.data.catalog.network.YaniSearchApi
import su.afk.yummy.tv.data.catalog.repository.DataStoreSearchHistoryRepository
import su.afk.yummy.tv.data.catalog.repository.YaniSearchRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchRepository

internal fun featureCatalogCommonDataModule(history: Scope.() -> DataStore<Preferences>) = module {
    single<SearchHistoryRepository> { DataStoreSearchHistoryRepository(history()) }
    single {
        val clientProvider = get<YaniClientProvider>()
        val fallback = get<YaniMirrorFallback>()
        YaniSearchApi(clientProvider::get, fallback)
    }
    single<SearchRepository> {
        YaniSearchRepository(
            api = get(),
            searchStorage = get(),
            settingsStore = get(),
        )
    }
}
