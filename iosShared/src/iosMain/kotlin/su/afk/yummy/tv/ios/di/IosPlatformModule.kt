package su.afk.yummy.tv.ios.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.NoOpAnalyticsTracker
import su.afk.yummy.tv.core.analytics.logcat.NoOpAnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.error.api.BasicErrorHandler
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.InMemoryRetryStorage
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.DefaultFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.yani.YANI_API_HOST
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yani.applyYaniHeaders
import su.afk.yummy.tv.core.network.yani.configureYaniApi
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketConnectionState
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketFrame
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.domain.player.model.PlayerCachePurgeResult
import su.afk.yummy.tv.domain.player.model.PlayerSourceData
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.alloha.AllohaTrackPreference
import su.afk.yummy.tv.domain.player.repository.AllohaTrackPreferenceRepository
import su.afk.yummy.tv.domain.player.repository.PlayerPlaybackCacheRepository
import su.afk.yummy.tv.domain.player.repository.PlayerSourceRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.player.repository.WatchProgressRepository
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.ImageViewNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.ios.IosBuildInfo

internal fun iosPlatformModule(): Module = module {
    single<String>(named("appVersionName")) { IosBuildInfo.VERSION_NAME }
    single<CoroutineScope>(named("IoApplicationScope")) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    } onClose { it?.cancel() }
    single<CoroutineScope>(named("DefaultApplicationScope")) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    } onClose { it?.cancel() }

    single<AppClock> {
        object : AppClock {
            override fun nowMillis(): Long = currentEpochMillis()
        }
    }

    single<StringProvider> {
        object : StringProvider {
            override fun getString(resource: StringResource): String = runBlocking { getString(resource) }
            override fun get(resId: Int): String = ""
            override fun get(resId: Int, vararg args: Any): String = ""
        }
    }

    single<AnalyticsTracker> { NoOpAnalyticsTracker }
    single<AnalyticsDeviceIdProvider> { NoOpAnalyticsDeviceIdProvider() }
    single<FeatureToggleProvider> { DefaultFeatureToggleProvider }
    single<FeatureToggleUpdateObserver> {
        object : FeatureToggleUpdateObserver {
            override val currentActivationId: Long = 0L
            override val updates: Flow<Long> = emptyFlow()
        }
    }
    single<VersionSupportChecker> {
        object : VersionSupportChecker {
            override fun isCurrentVersionSupported(): Boolean = true
        }
    }

    single<RetryStorage> { InMemoryRetryStorage() }
    single<ErrorHandler> {
        val nav = get<INavigationManager>()
        BasicErrorHandler { error ->
            nav.navigate(CommonScreenDestination.ErrorNavigatorDest(error = error))
        }
    }

    single<ImageCacheCleaner> {
        object : ImageCacheCleaner {
            override suspend fun clear() = Unit
        }
    }

    single<AppInterfaceModePreferences> {
        object : AppInterfaceModePreferences {
            private var mode: AppInterfaceMode = AppInterfaceMode.MOBILE
            override val selectedMode: AppInterfaceMode get() = mode
            override fun select(mode: AppInterfaceMode) {
                this.mode = mode
            }
            override fun consumePlayerSetupPending(): Boolean = false
        }
    }

    single<AppInterfaceLanguagePreferences> {
        object : AppInterfaceLanguagePreferences {
            private var language: AppInterfaceLanguage = AppInterfaceLanguage.SYSTEM
            override val selectedLanguage: AppInterfaceLanguage get() = language
            override fun select(language: AppInterfaceLanguage) {
                this.language = language
            }
        }
    }

    single<HttpClient>(named("YaniIosHttpClient")) {
        val settingsStore = get<YaniAccountSettingsStore>()
        val authPrefs = get<YaniAuthPreferences>()
        val headerPlugin = createClientPlugin("YaniIosHeaders") {
            onRequest { request, _ ->
                if (request.url.host == YANI_API_HOST) {
                    val token = runCatching { settingsStore.yaniApplicationToken.first() }.getOrDefault("")
                    val lang = runCatching { settingsStore.yaniContentLanguage.first().apiCode }.getOrDefault("ru")
                    val refresh = runCatching { authPrefs.refreshToken.first() }.getOrDefault("")
                    request.applyYaniHeaders(
                        applicationToken = token,
                        language = lang,
                        refreshToken = refresh,
                    )
                }
            }
        }
        HttpClient(Darwin) {
            configureYaniApi()
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 30_000
            }
            install(DefaultRequest) {
                url(YANI_BASE_URL)
            }
            install(headerPlugin)
        }
    } onClose { it?.close() }

    single<YaniClientProvider> {
        object : YaniClientProvider {
            override suspend fun get(): HttpClient = get(named("YaniIosHttpClient"))
        }
    }

    single {
        YaniMirrorFallback(
            staticMirrorSources = getAll<StaticMirrorYaniMirrorSource>().toSet(),
            staticMirrorCatalogSearchSources = getAll<StaticMirrorCatalogSearchSource>().toSet(),
            settingsStore = get(),
        )
    }

    single<YaniRealtimeClient> {
        object : YaniRealtimeClient {
            override val connectionState: StateFlow<YaniSocketConnectionState> =
                MutableStateFlow(YaniSocketConnectionState.DISCONNECTED)
            override val reconnected: SharedFlow<Unit> = MutableSharedFlow()
            override fun events(): Flow<YaniSocketFrame> = emptyFlow()
            override fun globalChatEvents(): Flow<YaniSocketFrame> = emptyFlow()
        }
    }

    single<EpisodeThumbnailResolver> {
        object : EpisodeThumbnailResolver {
            override fun candidateUrls(thumbnail: EpisodeThumbnail): Flow<String> = emptyFlow()
        }
    }

    single<IPlayerNavigator> { IosPlayerNavigator() }
    single<IImageViewNavigator> { ImageViewNavigator() }
    factory<IErrorScreenEntry> { IosErrorScreenEntry() }
    factory<IImageViewEntry> { IosImageViewEntry() }
    factory<IUpdateEntry> { IosUpdateEntry() }

    // Временные заглушки player-репозиториев до переноса :feature:player:data на KMP iOS.
    single<WatchProgressRepository> { IosNoOpWatchProgressRepository }
    single<PlayerStreamRepository> { IosNoOpPlayerStreamRepository }
    single<PlayerPlaybackCacheRepository> { IosNoOpPlayerPlaybackCacheRepository }
    single<PlayerSourceRepository> { IosNoOpPlayerSourceRepository }
    single<AllohaTrackPreferenceRepository> { IosNoOpAllohaTrackPreferenceRepository }
}

private object IosNoOpWatchProgressRepository : WatchProgressRepository {
    override suspend fun get(animeId: Int, episode: String): AnimeWatchProgress? = null
    override fun observeAll(): Flow<List<AnimeWatchProgress>> = MutableStateFlow(emptyList())
    override suspend fun getByAnime(animeId: Int): List<AnimeWatchProgress> = emptyList()
    override suspend fun save(
        animeId: Int,
        episode: String,
        videoId: Int,
        episodeUrl: String,
        positionMs: Long,
        durationMs: Long,
        updatedAt: Long,
        animeTitle: String,
        posterUrl: String,
        playerName: String,
        dubbing: String,
        screenshotUrl: String,
    ) = Unit

    override suspend fun saveContinueTarget(
        animeId: Int,
        episode: String,
        videoId: Int,
        episodeUrl: String,
        updatedAt: Long,
        animeTitle: String,
        posterUrl: String,
        playerName: String,
        dubbing: String,
        screenshotUrl: String,
    ) = Unit

    override suspend fun delete(animeId: Int, episode: String) = Unit
    override suspend fun suppressContinueWatchingDisplay(animeId: Int, suppressedAt: Long) = Unit
    override suspend fun allMeaningfulVideoProgress(): List<AnimeWatchProgress> = emptyList()
}

private object IosNoOpPlayerStreamRepository : PlayerStreamRepository {
    override suspend fun resolve(request: PlayerStreamRequest): PlayerStreamResolveResult =
        error("Player stream resolution is not yet wired on iOS")
    override fun invalidateResolveCache(iframeUrl: String) = Unit
    override fun releaseStreamSessions() = Unit
}

private object IosNoOpPlayerPlaybackCacheRepository : PlayerPlaybackCacheRepository {
    override suspend fun purge(): PlayerCachePurgeResult =
        PlayerCachePurgeResult(entries = 0, bytes = 0L)
}

private object IosNoOpPlayerSourceRepository : PlayerSourceRepository {
    override suspend fun getSources(
        animeId: Int,
        forceRefreshVideos: Boolean,
        extraSourceIds: Set<String>?,
    ): PlayerSourceData = PlayerSourceData(videos = emptyList())
}

private object IosNoOpAllohaTrackPreferenceRepository : AllohaTrackPreferenceRepository {
    override suspend fun get(animeId: Int, dubbing: String, player: String): AllohaTrackPreference? = null
    override suspend fun save(preference: AllohaTrackPreference) = Unit
}
