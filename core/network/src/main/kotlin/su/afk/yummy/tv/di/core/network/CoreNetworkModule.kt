package su.afk.yummy.tv.di.core.network

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.connectivity.AndroidNetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.di.NetworkModule
import su.afk.yummy.tv.core.network.yani.YaniApiConfig
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniContactTracker
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yani.YaniQuotaTracker
import su.afk.yummy.tv.core.network.yani.realtime.DefaultYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeConfig
import su.afk.yummy.tv.core.network.yani.realtime.YaniWebSocketFactory
import su.afk.yummy.tv.core.network.yani.realtime.di.RealtimeNetworkModule
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource

val coreNetworkModule = module {
    single { AndroidNetworkConnectivityMonitor(context = get()) }
    single { YaniApiConfig() }
    single { YaniContactTracker() }
    single { YaniQuotaTracker() }
    single {
        YaniHttpClientProvider(
            settingsStore = get(),
            yaniAuthPreferences = get(),
            okHttpClient = get(),
            apiConfig = get(),
            logRecordingSettings = get(),
            imageFormatSupport = get(),
            contactTracker = get(),
            quotaTracker = get(),
            scope = get(named("IoApplicationScope")),
        )
    }
    single<YaniClientProvider> { get<YaniHttpClientProvider>() }
    single {
        YaniMirrorFallback(
            staticMirrorSources = getAll<StaticMirrorYaniMirrorSource>().toSet(),
            staticMirrorCatalogSearchSources = getAll<StaticMirrorCatalogSearchSource>().toSet(),
            settingsStore = get(),
        )
    }
    single {
        DefaultYaniRealtimeClient(
            webSocketFactory = get(),
            config = get(),
            authPreferences = get(),
            settingsStore = get(),
            connectivityMonitor = get(),
            scope = get(named("IoApplicationScope")),
        )
    }
    single<NetworkConnectivityMonitor> { get<AndroidNetworkConnectivityMonitor>() }
    single<Json> { NetworkModule.provideJson() }
    single<OkHttpClient> { NetworkModule.provideOkHttpClient() }
    single<OkHttpClient>(named("StreamingOkHttp")) { NetworkModule.provideStreamingOkHttp(okHttpClient = get()) }
    single<OkHttpClient>(named("DownloadOkHttp")) { NetworkModule.provideDownloadOkHttp(okHttpClient = get()) }
    single<OkHttpClient>(named("AllohaOkHttp")) { NetworkModule.provideAllohaOkHttp(okHttpClient = get()) }
    single<HttpClient>(named("PlayerResolveClient")) {
        NetworkModule.providePlayerResolveClient(
            okHttpClient = get(),
        )
    }
    single<HttpClient>(named("UnauthenticatedJsonClient")) {
        NetworkModule.provideUnauthenticatedJsonClient(
            okHttpClient = get(),
            json = get(),
            logRecordingSettings = get(),
        )
    }
    single<HttpClient>(named("KodikHttpClient")) { NetworkModule.provideKodikHttpClient(okHttpClient = get()) }
    single<HttpClient>(named("TorrentHttpClient")) {
        NetworkModule.provideTorrentHttpClient(
            okHttpClient = get(),
            json = get(),
        )
    }
    single<YaniRealtimeClient> { get<DefaultYaniRealtimeClient>() }
    single<YaniWebSocketFactory> { RealtimeNetworkModule.provideYaniWebSocketFactory(okHttpClient = get()) }
    single<YaniRealtimeConfig> { RealtimeNetworkModule.provideYaniRealtimeConfig() }
}
