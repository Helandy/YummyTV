package su.afk.yummy.tv.desktop.di

import io.ktor.client.HttpClient
import okio.Path
import org.koin.core.module.Module
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
import su.afk.yummy.tv.core.preferences.settings.datastore.defaultDesktopSettingsPath
import su.afk.yummy.tv.core.storage.di.DesktopStorageModule
import su.afk.yummy.tv.di.feature.catalog.data.defaultDesktopSearchHistoryPath
import java.io.File

/**
 * Конфигурация путей, окружения и переопределений для сборки Koin-графа Desktop-приложения.
 */
data class DesktopAppConfig(
    val httpClient: (() -> HttpClient)? = null,
    val downloadDirectory: File? = null,
    val settingsPath: Path = defaultDesktopSettingsPath(),
    val dbFile: File = DesktopStorageModule.defaultDesktopDatabaseFile(),
    val searchHistoryPath: Path = defaultDesktopSearchHistoryPath(),
    val appDirectories: AppDirectories = defaultDesktopAppDirectories(),
    val secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    val env: (String) -> String? = System::getenv,
    val sourceModules: List<Module> = applicationModules(),
)
