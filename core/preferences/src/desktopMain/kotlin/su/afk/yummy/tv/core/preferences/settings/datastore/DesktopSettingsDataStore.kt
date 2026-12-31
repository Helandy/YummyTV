package su.afk.yummy.tv.core.preferences.settings.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.DesktopYaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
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
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val desktopDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

fun createDesktopPreferencesDataStore(filePath: Path = defaultDesktopSettingsPath()): DataStore<Preferences> =
    desktopDataStores.computeIfAbsent(filePath.normalized().toString()) {
        PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { filePath },
        )
    }

internal fun createDesktopSettingsDataStore(dataStore: DataStore<Preferences>): SettingsDataStore = SettingsDataStore(
    dataStore = dataStore,
    isDebugBuild = false,
    resolveSystemLanguage = {
        val languageCode = Locale.getDefault().language
        YaniContentLanguage.entries.firstOrNull {
            it.apiCode.equals(languageCode, ignoreCase = true)
        } ?: YaniContentLanguage.DEFAULT
    },
)

fun defaultDesktopSettingsPath(): Path {
    val dir = File(System.getProperty("user.home"), ".yummytv").apply { mkdirs() }
    return File(dir, "app_settings.preferences_pb").absolutePath.toPath()
}

fun desktopPreferencesModule(
    filePath: Path = defaultDesktopSettingsPath(),
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
): Module = module {
    single<DataStore<Preferences>> { createDesktopPreferencesDataStore(filePath) }
    single<DesktopSecretStore> { secretStore }
    single { createDesktopSettingsDataStore(get()) }
    single<YaniAuthPreferences> { DesktopYaniAuthPreferences(get()) }
    single { DataStoreAppLifecycleSettingsStore(store = get(), installTimeProvider = { System.currentTimeMillis() }) }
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
    single<su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider> {
        DataStoreBrowserUserAgentProvider(get(), get(org.koin.core.qualifier.named("IoApplicationScope")))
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
    single { DataStoreAppLogRecordingSettings(settingsStore = get(), scope = get(named("IoApplicationScope"))) }
    single<AppLogRecordingSettings> { get<DataStoreAppLogRecordingSettings>() }
}
