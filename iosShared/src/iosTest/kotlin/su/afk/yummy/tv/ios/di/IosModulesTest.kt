package su.afk.yummy.tv.ios.di

import kotlinx.coroutines.runBlocking
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogExporter
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogSink
import su.afk.yummy.tv.core.analytics.ios.IosAnalyticsInitializer
import su.afk.yummy.tv.core.analytics.ios.IosAppMetricaBridge
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.featuretoggle.ios.IosFeatureToggleInitializer
import su.afk.yummy.tv.core.featuretoggle.ios.IosVarioqubBridge
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.yani.realtime.IosYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.interfacelanguage.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.core.utils.system.StorageInspector
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.player.repository.AllohaTrackPreferenceRepository
import su.afk.yummy.tv.domain.player.repository.ExtraStreamRepository
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.player.repository.WatchProgressRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.collection.navigator.CollectionDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodesDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.ui.mobile.MobileMainGraph
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileNavigationHolder
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.playersetup.PlayerSetupViewModel
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination
import su.afk.yummy.tv.ios.IosPlatformBridges
import su.afk.yummy.tv.ios.episodepush.IosEpisodePushRunner
import su.afk.yummy.tv.ios.outbox.IosPendingMutationSyncScheduler
import su.afk.yummy.tv.ios.parseIosDeepLink
import su.afk.yummy.tv.ios.update.IosUpdateEntry
import su.afk.yummy.tv.source.availability.domain.repository.AvailabilityRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IosModulesTest {
    @Test
    fun koinGraphResolvesMobileMainGraphAndRootViewModels() {
        val suiteName = "IosModulesTest.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        val app = koinApplication {
            allowOverride(false)
            modules(iosMainArchitectureModules(userDefaults = defaults))
        }
        try {
            val koin = app.koin
            assertNotNull(koin.get<MobileMainGraph>())
            val holder = koin.get<MobileNavigationHolder>()
            assertEquals(24, holder.registrars.size)
            assertNotNull(koin.get<AppInterfaceModePreferences>())
            assertNotNull(koin.get<MainViewModel>())
            assertNotNull(koin.get<PlayerSetupViewModel>())
            assertNotNull(koin.get<HomeViewModel>())
            assertNotNull(koin.get<CatalogViewModel>())
            assertNotNull(koin.get<LibraryViewModel>())
            assertNotNull(koin.get<ScheduleViewModel>())
            assertNotNull(koin.get<AccountViewModel>())
            assertNotNull(koin.get<SettingsViewModel>())
            assertNotNull(koin.get<PlayerViewModel.Factory>())
            assertNotNull(koin.get<PlayerStreamRepository>())
            assertNotNull(koin.get<AllohaTrackPreferenceRepository>())
            assertNotNull(koin.get<WatchProgressRepository>())
            assertNotNull(koin.get<AvailabilityRepository>())
            assertNotNull(koin.get<EpisodeThumbnailResolver>())
            assertNotNull(koin.get<KodikThumbnailCacheIO>())
            assertEquals(1, koin.getAll<StaticMirrorAvailabilitySource>().size)
            assertEquals(1, koin.getAll<StaticMirrorYaniMirrorSource>().size)
            assertEquals(1, koin.getAll<StaticMirrorCatalogSearchSource>().size)
            assertEquals(1, koin.getAll<StaticMirrorTmdbMetadataSource>().size)
            assertEquals(1, koin.getAll<EpisodeFlagsSource>().size)
            assertEquals(1, koin.getAll<PosterMirrorFallbackInitializer>().size)
            assertEquals(19, koin.getAll<ExtraVideoRepository>().size)
            assertEquals(19, koin.getAll<ExtraStreamRepository>().size)
            assertEquals(1, koin.getAll<OpenSubtitlesRepository>().size)
            assertIs<IosYaniRealtimeClient>(koin.get<YaniRealtimeClient>())
            assertIs<IosPendingMutationSyncScheduler>(koin.get<PendingMutationSyncScheduler>())
            assertNotNull(koin.get<IosEpisodePushRunner>())
            assertNotNull(koin.get<StorageInspector>())
            assertNotNull(koin.get<DiagnosticLogSink>())
            assertNotNull(koin.get<DiagnosticLogExporter>())
            assertEquals(false, koin.get<Boolean>(named("isDebugBuild")))
            assertNotNull(koin.get<UpdateRepository>())
            assertIs<IosUpdateEntry>(koin.get<IUpdateEntry>())
            val langPrefs = koin.get<AppInterfaceLanguagePreferences>()
            assertEquals(AppInterfaceLanguage.SYSTEM, langPrefs.selectedLanguage)
            langPrefs.select(AppInterfaceLanguage.ENGLISH)
            assertEquals(AppInterfaceLanguage.ENGLISH, langPrefs.selectedLanguage)
            langPrefs.select(AppInterfaceLanguage.SYSTEM)
        } finally {
            app.close()
            defaults.removePersistentDomainForName(suiteName)
        }
    }

    @Test
    fun mainViewModelOpensPlayerSetupOnlyOnFirstLaunch() {
        val suiteName = "IosModulesTest.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        try {
            val firstLaunchApp = koinApplication {
                allowOverride(false)
                modules(iosMainArchitectureModules(userDefaults = defaults))
            }
            try {
                val nav = firstLaunchApp.koin.get<INavigationManager>()
                firstLaunchApp.koin.get<MainViewModel>()
                assertEquals(PlayerSetupDestination, nav.backStack.lastOrNull())
            } finally {
                firstLaunchApp.close()
            }

            val secondLaunchApp = koinApplication {
                allowOverride(false)
                modules(iosMainArchitectureModules(userDefaults = defaults))
            }
            try {
                val nav = secondLaunchApp.koin.get<INavigationManager>()
                secondLaunchApp.koin.get<MainViewModel>()
                assertNotEquals(PlayerSetupDestination, nav.backStack.lastOrNull())
            } finally {
                secondLaunchApp.close()
            }
        } finally {
            defaults.removePersistentDomainForName(suiteName)
        }
    }

    @Test
    fun parseIosDeepLinkHandlesCustomSchemeAndSiteUrls() {
        assertEquals(HomeDestination, parseIosDeepLink("yummytv://home"))
        assertEquals(DetailsDestination(animeId = 42), parseIosDeepLink("yummytv://details/42"))
        assertEquals(DetailsEpisodesDestination(animeId = 42), parseIosDeepLink("yummytv://episodes/42"))
        assertEquals(CollectionDestination(collectionId = 7), parseIosDeepLink("yummytv://collection/7"))
        assertEquals(VideoDownloadDestination, parseIosDeepLink("yummytv://downloads"))
        assertEquals(
            DetailsSiteLinkDestination(slug = "frieren"),
            parseIosDeepLink("https://yani.tv/catalog/item/frieren"),
        )
        assertEquals(
            CollectionDestination(collectionId = 15),
            parseIosDeepLink("https://yummyani.me/catalog/collection/15"),
        )
        assertNull(parseIosDeepLink("https://example.com/catalog/item/test"))
    }

    @Test
    fun analyticsAndVarioqubBridgesWireThroughKoinInReleaseAndDebug() {
        val suiteName = "IosModulesTest.Bridges.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        val fakeAppMetrica = FakeAppMetricaBridge()
        val fakeVarioqub = FakeVarioqubBridge(
            strings = mapOf(FeatureFlags.minSupportedAppVersion.key to "99.0.0"),
        )
        val releaseApp = koinApplication {
            allowOverride(false)
            modules(
                iosMainArchitectureModules(
                    userDefaults = defaults,
                    bridges = IosPlatformBridges(
                        isDebug = false,
                        appMetricaBridge = fakeAppMetrica,
                        varioqubBridge = fakeVarioqub,
                    ),
                ),
            )
        }
        try {
            val koin = releaseApp.koin
            koin.get<IosAnalyticsInitializer>().initialize("test-api-key")
            assertEquals("test-api-key", fakeAppMetrica.activatedKey)

            koin.get<AnalyticsTracker>().track("ios_open", mapOf("screen" to "home"))
            assertEquals(listOf("ios_open" to mapOf("screen" to "home")), fakeAppMetrica.events)

            val deviceId = runBlocking { koin.get<AnalyticsDeviceIdProvider>().deviceId() }
            assertEquals("hash-123", deviceId)

            koin.get<IosFeatureToggleInitializer>().initialize("appmetrica.123")
            assertEquals(true, fakeVarioqub.useAppMetricaAdapter)
            assertEquals(60L, fakeVarioqub.throttleIntervalSeconds)
            assertEquals(false, fakeVarioqub.enableLogs)
            assertEquals(2L, koin.get<FeatureToggleUpdateObserver>().currentActivationId)
            assertEquals("99.0.0", koin.get<FeatureToggleProvider>().getString(FeatureFlags.minSupportedAppVersion))
            assertEquals(false, koin.get<VersionSupportChecker>().isCurrentVersionSupported())
        } finally {
            releaseApp.close()
            defaults.removePersistentDomainForName(suiteName)
        }

        val debugAppMetrica = FakeAppMetricaBridge()
        val debugVarioqub = FakeVarioqubBridge()
        val debugApp = koinApplication {
            allowOverride(false)
            modules(
                iosMainArchitectureModules(
                    userDefaults = defaults,
                    bridges = IosPlatformBridges(
                        isDebug = true,
                        appMetricaBridge = debugAppMetrica,
                        varioqubBridge = debugVarioqub,
                    ),
                ),
            )
        }
        try {
            val koin = debugApp.koin
            koin.get<IosAnalyticsInitializer>().initialize("test-api-key")
            assertNull(debugAppMetrica.activatedKey)

            koin.get<IosFeatureToggleInitializer>().initialize("appmetrica.123")
            assertEquals(false, debugVarioqub.useAppMetricaAdapter)
            assertEquals(2L, debugVarioqub.throttleIntervalSeconds)
            assertEquals(true, debugVarioqub.enableLogs)
        } finally {
            debugApp.close()
            defaults.removePersistentDomainForName(suiteName)
        }
    }

    private class FakeAppMetricaBridge : IosAppMetricaBridge {
        var activatedKey: String? = null
        val events = mutableListOf<Pair<String, Map<String, String>>>()

        override fun activate(apiKey: String) {
            activatedKey = apiKey
        }

        override fun reportEvent(
            name: String,
            params: Map<String, String>,
        ) {
            events += name to params
        }

        override fun reportError(
            identifier: String,
            message: String,
            stackTrace: String,
        ) = Unit

        override fun sendEventsBuffer() = Unit

        override fun requestDeviceIdHash(onResult: (String?) -> Unit) {
            onResult("hash-123")
        }
    }

    private class FakeVarioqubBridge(
        private val booleans: Map<String, Boolean> = emptyMap(),
        private val strings: Map<String, String> = emptyMap(),
    ) : IosVarioqubBridge {
        var useAppMetricaAdapter: Boolean? = null
        var throttleIntervalSeconds: Long? = null
        var enableLogs: Boolean? = null

        override fun initialize(
            clientId: String,
            useAppMetricaAdapter: Boolean,
            throttleIntervalSeconds: Long,
            enableLogs: Boolean,
        ) {
            this.useAppMetricaAdapter = useAppMetricaAdapter
            this.throttleIntervalSeconds = throttleIntervalSeconds
            this.enableLogs = enableLogs
        }

        override fun activateConfig(onComplete: () -> Unit) = onComplete()

        override fun fetchConfig(
            onSuccess: () -> Unit,
            onError: (String) -> Unit,
        ) = onSuccess()

        override fun getBoolean(
            key: String,
            defaultValue: Boolean,
        ): Boolean = booleans[key] ?: defaultValue

        override fun getString(
            key: String,
            defaultValue: String,
        ): String = strings[key] ?: defaultValue
    }
}
