package su.afk.yummy.tv.di.feature.catalog.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.data.catalog.network.YaniSearchApi
import su.afk.yummy.tv.data.catalog.repository.DataStoreSearchHistoryRepository
import su.afk.yummy.tv.data.catalog.repository.YaniSearchRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchRepository
import java.io.File

fun defaultDesktopSearchHistoryPath(): Path {
    val dir = File(System.getProperty("user.home"), ".yummytv").apply { mkdirs() }
    return File(dir, "search_history.preferences_pb").absolutePath.toPath()
}

fun desktopCatalogDataModule(
    historyPath: Path = defaultDesktopSearchHistoryPath(),
): Module = module {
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
    single<SearchHistoryRepository> {
        val dataStore = PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { historyPath },
        )
        DataStoreSearchHistoryRepository(dataStore)
    }
}
