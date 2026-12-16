package su.afk.yummy.tv.data.catalog.di

import android.content.Context
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.search.SearchStorage
import su.afk.yummy.tv.data.catalog.network.YaniSearchApi
import su.afk.yummy.tv.data.catalog.repository.DataStoreSearchHistoryRepository
import su.afk.yummy.tv.data.catalog.repository.YaniSearchRepository
import su.afk.yummy.tv.data.catalog.storage.searchHistoryDataStore
import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchRepository

object CatalogDataModule {

    fun provideYaniSearchApi(clientProvider: YaniHttpClientProvider, fallback: YaniMirrorFallback): YaniSearchApi =
        YaniSearchApi(clientProvider::get, fallback)

    fun provideSearchRepository(
        api: YaniSearchApi,
        searchStorage: SearchStorage,
        settingsStore: YaniAccountSettingsStore,
    ): SearchRepository =
        YaniSearchRepository(api, searchStorage, settingsStore)

    fun provideSearchHistoryRepository(
        context: Context,
    ): SearchHistoryRepository = DataStoreSearchHistoryRepository(context.searchHistoryDataStore)
}
