// Синхронная инициализация DI-графа Desktop.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.desktop.di

import coil3.disk.DiskCache
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.StringResource
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.NoOpAnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.BasicErrorHandler
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.InMemoryRetryStorage
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.DefaultFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.DesktopConnectivity
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.di.desktopSharedHttpClientsModule
import su.afk.yummy.tv.core.network.platformClient
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yani.buildDesktopYaniHttpClient
import su.afk.yummy.tv.core.network.yani.realtime.DefaultYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.di.RealtimeNetworkModule
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.datastore.desktopPreferencesModule
import su.afk.yummy.tv.core.storage.di.desktopStorageModule
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.utils.kodik.KodikThumbnailCacheIO
import su.afk.yummy.tv.core.utils.kodik.ResolveKodikThumbnailUrlUseCase
import su.afk.yummy.tv.domain.player.model.PlayerCachePurgeResult
import su.afk.yummy.tv.domain.player.repository.PlayerPlaybackCacheRepository
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import org.jetbrains.compose.resources.getString as composeGetString

internal fun desktopPlatformModules(config: DesktopAppConfig): List<Module> = listOf(
    desktopSharedHttpClientsModule,
    desktopPreferencesModule(filePath = config.settingsPath, secretStore = config.secretStore),
    desktopStorageModule(dbFile = config.dbFile, includeDefaultMutationScheduler = false),
    module {
        single { config.appDirectories }
        single { platformClient() } onClose { it?.close() }
        single<AppClock> {
            object : AppClock {
                override fun nowMillis(): Long = System.currentTimeMillis()
            }
        }
        single<String>(named("appVersionName")) {
            checkNotNull(BasicErrorHandler::class.java.getResourceAsStream("/yummytv-version.txt"))
                .bufferedReader().use { it.readText().trim() }
        }
        single<CoroutineScope>(named("IoApplicationScope")) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        } onClose { it?.cancel() }
        single<PendingMutationSyncScheduler> {
            val scope: CoroutineScope = get(named("IoApplicationScope"))
            object : PendingMutationSyncScheduler {
                override fun scheduleFlush() {
                    scope.launch {
                        try {
                            get<PendingMutationFlusher>().flush()
                        } catch (_: Throwable) {
                            // Повторим при следующем триггере/синхронизации.
                        }
                    }
                }
            }
        }
        single<AnalyticsTracker> { NoOpAnalyticsTracker }
        single<FeatureToggleProvider> { DefaultFeatureToggleProvider }
        single<FeatureToggleUpdateObserver> {
            object : FeatureToggleUpdateObserver {
                override val currentActivationId: Long = 0L
                override val updates: Flow<Long> = emptyFlow()
            }
        }
        single<ErrorHandler> {
            val nav = get<INavigationManager>()
            BasicErrorHandler { error ->
                nav.navigate(CommonScreenDestination.ErrorNavigatorDest(error = error))
            }
        }
        single<RetryStorage> { InMemoryRetryStorage() }
        single<StringProvider> {
            object : StringProvider {
                override fun getString(resource: StringResource): String = runBlocking { composeGetString(resource) }

                override fun getString(
                    resource: StringResource,
                    vararg args: Any,
                ): String = runBlocking { composeGetString(resource, *args) }

                override fun get(resId: Int): String = ""
                override fun get(
                    resId: Int,
                    vararg args: Any,
                ): String = ""
            }
        }
        single<PlayerPlaybackCacheRepository> {
            val cacheDir = config.appDirectories.cacheDir
            object : PlayerPlaybackCacheRepository {
                override suspend fun purge(): PlayerCachePurgeResult {
                    val playerCache = java.io.File(cacheDir, "player")
                    if (!playerCache.isDirectory) return PlayerCachePurgeResult(entries = 0, bytes = 0L)
                    var entries = 0
                    var bytes = 0L
                    playerCache.walkBottomUp().forEach { file ->
                        if (file == playerCache) return@forEach
                        val size = if (file.isFile) file.length() else 0L
                        if (file.delete()) {
                            if (size > 0L || file.name.isNotEmpty()) entries++
                            bytes += size
                        }
                    }
                    return PlayerCachePurgeResult(entries = entries, bytes = bytes)
                }
            }
        }
        single<AppInterfaceModePreferences> {
            object : AppInterfaceModePreferences {
                override val selectedMode: AppInterfaceMode = AppInterfaceMode.TV
                override fun select(mode: AppInterfaceMode) = Unit
                override fun consumePlayerSetupPending(): Boolean = false
            }
        }
        single<DiskCache>(named("KodikThumbnailDiskCache")) {
            DiskCache.Builder()
                .directory(config.appDirectories.cacheDir.resolve("kodik_thumbnails").toOkioPath())
                .maxSizeBytes(15L * 1024L * 1024L)
                .build()
        }
        single {
            KodikThumbnailCacheIO(
                diskCache = get(named("KodikThumbnailDiskCache")),
                httpClient = get(named("KodikHttpClient")),
            )
        }
        single {
            ResolveKodikThumbnailUrlUseCase(
                httpClient = get(named("KodikHttpClient")),
                scope = get(named("IoApplicationScope")),
                userAgents = get(),
                clock = get(),
            )
        }
        single<HttpClient>(named("YaniDesktopHttpClient")) {
            val clientSettings = get<ClientSettingsRepository>()
            val settingsStore = get<su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore>()
            config.httpClient?.invoke() ?: buildDesktopYaniHttpClient(
                settingsStore = settingsStore,
                yaniAuthPreferences = get(),
                applicationTokens = combine(
                    clientSettings.state.map { it.applicationToken },
                    settingsStore.yaniApplicationToken,
                ) { clientToken, storeToken ->
                    clientToken.trim().ifBlank { storeToken.trim() }
                },
                initialApplicationToken = clientSettings.state.value.applicationToken,
                fallbackApplicationToken = { clientSettings.state.value.applicationToken },
                fallbackLanguage = { clientSettings.state.value.language },
                scope = get(named("IoApplicationScope")),
            )
        } onClose { if (config.httpClient == null) it?.close() }
        single<YaniClientProvider> {
            object : YaniClientProvider {
                override suspend fun get(): HttpClient = get(named("YaniDesktopHttpClient"))
            }
        }
        single {
            YaniMirrorFallback(
                staticMirrorSources = getAll<StaticMirrorYaniMirrorSource>().toSet(),
                staticMirrorCatalogSearchSources = getAll<StaticMirrorCatalogSearchSource>().toSet(),
                settingsStore = get(),
            )
        }
        single<NetworkConnectivityMonitor> { DesktopConnectivity(get(named("IoApplicationScope"))) }
        single<YaniRealtimeClient> {
            val scope = get<CoroutineScope>(named("IoApplicationScope"))
            DefaultYaniRealtimeClient(
                webSocketFactory = RealtimeNetworkModule.desktopSocketFactory(),
                config = RealtimeNetworkModule.provideYaniRealtimeConfig(),
                authPreferences = get(),
                settingsStore = get(),
                connectivityMonitor = get(),
                scope = scope,
            )
        }
    },
)
