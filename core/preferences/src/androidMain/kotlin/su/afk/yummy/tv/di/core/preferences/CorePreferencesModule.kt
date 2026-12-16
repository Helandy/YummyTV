package su.afk.yummy.tv.di.core.preferences

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.DefaultTokenCipherFactory
import su.afk.yummy.tv.core.preferences.auth.SecureYaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.TokenCipherFactory
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interface_language.SharedPreferencesAppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.interface_mode.SharedPreferencesAppInterfaceModePreferences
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
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreAppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreAppLogRecordingSettings
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreAppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreBrowserUserAgentProvider
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreEpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStorePlayerSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreSearchSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreSourceStarsSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreTorrentSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreVideoDownloadSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreVideoExportSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.DataStoreYaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.SettingsDataStore
import su.afk.yummy.tv.core.preferences.settings.datastore.androidInstallTimeProvider
import su.afk.yummy.tv.core.preferences.settings.datastore.createAndroidSettingsDataStore
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider

val corePreferencesModule = module {
    factory { SecureYaniAuthPreferences(
            context = get(),
            settingsStore = get(),
            analyticsTracker = get(),
            cipherFactory = get(),
        ) }
    factory { DefaultTokenCipherFactory() }
    factory { SharedPreferencesAppInterfaceLanguagePreferences(context = get()) }
    factory { SharedPreferencesAppInterfaceModePreferences(context = get()) }
    single { DataStoreAppLifecycleSettingsStore(store = get(), installTimeProvider = androidInstallTimeProvider(get())) }
    single { DataStoreAppLogRecordingSettings(settingsStore = get(), scope = get(named("IoApplicationScope"))) }
    single { DataStoreAppearanceSettingsStore(store = get()) }
    single { DataStoreBrowserUserAgentProvider(settingsStore = get(), scope = get(named("IoApplicationScope"))) }
    single { DataStoreEpisodePushSettingsStore(store = get()) }
    single { DataStorePlayerSettingsStore(store = get()) }
    single { DataStoreSearchSettingsStore(store = get()) }
    single { DataStoreSettingsStore(
            store = get(),
            appearance = get(),
            player = get(),
            yaniAccount = get(),
            videoExport = get(),
            videoDownload = get(),
            appLifecycle = get(),
            search = get(),
            torrent = get(),
        ) }
    single { DataStoreSourceStarsSettingsStore(store = get()) }
    single { DataStoreTorrentSettingsStore(store = get()) }
    single { DataStoreVideoDownloadSettingsStore(store = get()) }
    single { DataStoreVideoExportSettingsStore(store = get()) }
    single { DataStoreYaniAccountSettingsStore(store = get(), auth = get()) }
    single { createAndroidSettingsDataStore(context = get()) }
    single<SettingsStore> { get<DataStoreSettingsStore>() }
    single<YaniAccountSettingsStore> { get<DataStoreYaniAccountSettingsStore>() }
    single<PlayerSettingsStore> { get<DataStorePlayerSettingsStore>() }
    single<BrowserUserAgentProvider> { get<DataStoreBrowserUserAgentProvider>() }
    single<AppLogRecordingSettings> { get<DataStoreAppLogRecordingSettings>() }
    single<AppearanceSettingsStore> { get<DataStoreAppearanceSettingsStore>() }
    single<VideoExportSettingsStore> { get<DataStoreVideoExportSettingsStore>() }
    single<VideoDownloadSettingsStore> { get<DataStoreVideoDownloadSettingsStore>() }
    single<AppLifecycleSettingsStore> { get<DataStoreAppLifecycleSettingsStore>() }
    single<TorrentSettingsStore> { get<DataStoreTorrentSettingsStore>() }
    single<AppInterfaceModePreferences> { get<SharedPreferencesAppInterfaceModePreferences>() }
    single<AppInterfaceLanguagePreferences> { get<SharedPreferencesAppInterfaceLanguagePreferences>() }
    single<TokenCipherFactory> { get<DefaultTokenCipherFactory>() }
    single<YaniAuthPreferences> { get<SecureYaniAuthPreferences>() }
    single<SearchSettingsStore> { get<DataStoreSearchSettingsStore>() }
    single<SourceStarsSettingsStore> { get<DataStoreSourceStarsSettingsStore>() }
    single<EpisodePushSettingsStore> { get<DataStoreEpisodePushSettingsStore>() }
}
