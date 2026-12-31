package su.afk.yummy.tv.di.feature.catalog.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import java.io.File

fun defaultDesktopSearchHistoryPath(): Path {
    val dir = File(System.getProperty("user.home"), ".yummytv").apply { mkdirs() }
    return File(dir, "search_history.preferences_pb").absolutePath.toPath()
}

fun desktopCatalogDataModule(historyPath: Path = defaultDesktopSearchHistoryPath()): Module =
    featureCatalogCommonDataModule {
        PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { historyPath },
        )
    }
