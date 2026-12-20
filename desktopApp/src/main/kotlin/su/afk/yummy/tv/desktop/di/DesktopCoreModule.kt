package su.afk.yummy.tv.desktop.di

import io.ktor.client.HttpClient
import java.io.File
import okio.Path
import org.koin.core.module.Module
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
import su.afk.yummy.tv.core.preferences.settings.datastore.defaultDesktopSettingsPath
import su.afk.yummy.tv.core.storage.di.DesktopStorageModule
import su.afk.yummy.tv.di.feature.catalog.data.defaultDesktopSearchHistoryPath

fun defaultDesktopAppDirectories(): AppDirectories {
    val root = File(System.getProperty("user.home"), ".yummytv")
    return AppDirectories(root, File(root, "cache"))
}

fun desktopMainArchitectureModules(config: DesktopAppConfig = DesktopAppConfig()): List<Module> =
    config.sourceModules +
        desktopFeatureDataAndDomainModules(config) +
        desktopFeaturePresentationModules() +
        desktopPlatformModules(config) +
        desktopFeatureUiModules()

fun desktopMainArchitectureModules(
    httpClient: (() -> HttpClient)? = null,
    downloadDirectory: File? = null,
    settingsPath: Path = defaultDesktopSettingsPath(),
    dbFile: File = DesktopStorageModule.defaultDesktopDatabaseFile(),
    searchHistoryPath: Path = defaultDesktopSearchHistoryPath(),
    appDirectories: AppDirectories = defaultDesktopAppDirectories(),
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    env: (String) -> String? = System::getenv,
    sourceModules: List<Module> = applicationModules(),
): List<Module> = desktopMainArchitectureModules(
    DesktopAppConfig(
        httpClient = httpClient,
        downloadDirectory = downloadDirectory,
        settingsPath = settingsPath,
        dbFile = dbFile,
        searchHistoryPath = searchHistoryPath,
        appDirectories = appDirectories,
        secretStore = secretStore,
        env = env,
        sourceModules = sourceModules,
    ),
)
