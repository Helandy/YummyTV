package su.afk.yummy.tv.core.preferences.settings.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSDate
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.Foundation.timeIntervalSince1970
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.IosKeychainSecretStore
import su.afk.yummy.tv.core.preferences.auth.IosYaniAuthPreferences
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.interfacemode.IosAppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SearchSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.preferences.settings.SourceStarsSettingsStore
import su.afk.yummy.tv.core.preferences.settings.TorrentSettingsStore
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.core.preferences.settings.VideoExportSettingsStore
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider

private val iosDataStores = mutableMapOf<String, DataStore<Preferences>>()

fun createIosPreferencesDataStore(
    filePath: Path = defaultIosSettingsPath(),
): DataStore<Preferences> {
    val key = filePath.normalized().toString()
    return iosDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { filePath },
        )
    }
}

internal fun createIosSettingsDataStore(
    dataStore: DataStore<Preferences>,
): SettingsDataStore = SettingsDataStore(
    dataStore = dataStore,
    isDebugBuild = false,
    resolveSystemLanguage = {
        val languageCode = NSLocale.currentLocale.languageCode
        YaniContentLanguage.entries.firstOrNull {
            it.apiCode.equals(languageCode, ignoreCase = true)
        } ?: YaniContentLanguage.DEFAULT
    },
)

@OptIn(ExperimentalForeignApi::class)
fun defaultIosSettingsPath(): Path {
    val documentsDir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path ?: error("Не удалось определить каталог Documents для DataStore iOS")
    return "$documentsDir/app_settings.preferences_pb".toPath()
}

fun iosPreferencesModule(
    filePath: Path = defaultIosSettingsPath(),
    secretStore: IosKeychainSecretStore = IosKeychainSecretStore(),
    userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
): Module = module {
    single<DataStore<Preferences>> { createIosPreferencesDataStore(filePath) }
    single<IosKeychainSecretStore> { secretStore }
    single<AppInterfaceModePreferences> { IosAppInterfaceModePreferences(userDefaults) }
    single { createIosSettingsDataStore(get()) }
    single<YaniAuthPreferences> { IosYaniAuthPreferences(get()) }
    single {
        DataStoreAppLifecycleSettingsStore(
            store = get(),
            installTimeProvider = { (NSDate().timeIntervalSince1970 * 1000.0).toLong() },
        )
    }
    single { DataStoreAppearanceSettingsStore(store = get()) }
    single { DataStoreEpisodePushSettingsStore(store = get()) }
    single { DataStorePlayerSettingsStore(store = get()) }
    single { DataStoreSearchSettingsStore(store = get()) }
    single { DataStoreSourceStarsSettingsStore(store = get()) }
    single { DataStoreTorrentSettingsStore(store = get()) }
    single { DataStoreVideoDownloadSettingsStore(store = get()) }
    single { DataStoreVideoExportSettingsStore(store = get()) }
    single { DataStoreYaniAccountSettingsStore(store = get(), auth = get()) }
    single {
        DataStoreSettingsStore(
            store = get(),
            appearance = get(),
            player = get(),
            yaniAccount = get(),
            videoExport = get(),
            videoDownload = get(),
            appLifecycle = get(),
            search = get(),
            torrent = get(),
        )
    }
    single<SettingsStore> { get<DataStoreSettingsStore>() }
    single<YaniAccountSettingsStore> { get<DataStoreYaniAccountSettingsStore>() }
    single<BrowserUserAgentProvider> {
        DataStoreBrowserUserAgentProvider(get(), get(named("IoApplicationScope")))
    }
    single<PlayerSettingsStore> { get<DataStorePlayerSettingsStore>() }
    single<AppearanceSettingsStore> { get<DataStoreAppearanceSettingsStore>() }
    single<VideoExportSettingsStore> { get<DataStoreVideoExportSettingsStore>() }
    single<VideoDownloadSettingsStore> { get<DataStoreVideoDownloadSettingsStore>() }
    single<AppLifecycleSettingsStore> { get<DataStoreAppLifecycleSettingsStore>() }
    single<TorrentSettingsStore> { get<DataStoreTorrentSettingsStore>() }
    single<SearchSettingsStore> { get<DataStoreSearchSettingsStore>() }
    single<SourceStarsSettingsStore> { get<DataStoreSourceStarsSettingsStore>() }
    single<EpisodePushSettingsStore> { get<DataStoreEpisodePushSettingsStore>() }
    single<AppLogRecordingSettings> {
        DataStoreAppLogRecordingSettings(
            settingsStore = get(),
            scope = get(named("IoApplicationScope")),
        )
    }
}
