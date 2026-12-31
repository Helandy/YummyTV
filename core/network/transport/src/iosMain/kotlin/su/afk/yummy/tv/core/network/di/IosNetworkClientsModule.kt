package su.afk.yummy.tv.core.network.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.DarwinClientEngineConfig
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.network.connectivity.IosConnectivity
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.YANI_API_HOST
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniQuotaTracker
import su.afk.yummy.tv.core.network.yani.applyYaniHeaders
import su.afk.yummy.tv.core.network.yani.configureYaniApi
import su.afk.yummy.tv.core.network.yani.realtime.IosYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeConfig
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthConfig
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences

/**
 * Базовые Ktor Darwin HTTP-клиенты и мониторинг сети для iOS.
 */
fun iosNetworkClientsModule(): Module = module {
    single<NetworkConnectivityMonitor> { IosConnectivity() } onClose { (it as? IosConnectivity)?.close() }
    single<HttpClient> { createIosJsonHttpClient() } onClose { it?.close() }
    single<HttpClient>(named("UnauthenticatedJsonClient")) { createIosJsonHttpClient() } onClose { it?.close() }
    single<HttpClient>(named("ImageHttpClient")) { createIosImageHttpClient() } onClose { it?.close() }
    single { YaniQuotaTracker() }
    single<HttpClient>(named("YaniIosHttpClient")) {
        createYaniIosHttpClient(
            settingsStore = get(),
            authPrefs = get(),
            quotaTracker = get(),
        )
    } onClose { it?.close() }
    single<YaniClientProvider> {
        object : YaniClientProvider {
            override suspend fun get(): HttpClient = get(named("YaniIosHttpClient"))
        }
    }
    single<HttpClient>(named("PlayerResolveClient")) { createIosTimeoutHttpClient() } onClose { it?.close() }
    single<HttpClient>(named("TorrentHttpClient")) { createIosJsonHttpClient() } onClose { it?.close() }
    single<YaniRealtimeClient> {
        IosYaniRealtimeClient(
            config = YaniRealtimeConfig(),
            authPreferences = get(),
            settingsStore = get(),
            connectivityMonitor = get(),
            scope = get<CoroutineScope>(named("IoApplicationScope")),
        )
    }
}

private fun createIosTimeoutHttpClient(): HttpClient = HttpClient(Darwin) {
    engine { configureIosSession() }
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 30_000
    }
}

private fun createIosJsonHttpClient(): HttpClient = HttpClient(Darwin) {
    engine { configureIosSession() }
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 30_000
    }
    install(ContentNegotiation) {
        json(YaniApiJson)
    }
}

private fun createIosImageHttpClient(): HttpClient {
    val mirrorAuthPlugin = createClientPlugin("StaticMirrorAuthIos") {
        onRequest { request, _ ->
            val headerName = StaticMirrorAuthConfig.headerName
            val token = StaticMirrorAuthConfig.token
            if (!headerName.isNullOrBlank() && !token.isNullOrBlank() &&
                StaticMirrorAuthConfig.isMirrorHost(request.url.host)
            ) {
                request.headers.append(headerName, token)
            }
        }
    }
    return HttpClient(Darwin) {
        engine { configureIosSession() }
        install(mirrorAuthPlugin)
    }
}

private fun createYaniIosHttpClient(
    settingsStore: YaniAccountSettingsStore,
    authPrefs: YaniAuthPreferences,
    quotaTracker: YaniQuotaTracker,
): HttpClient {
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
        onResponse { response ->
            if (response.call.request.url.host == YANI_API_HOST) {
                quotaTracker.onResponseHeaders(response.headers)
            }
        }
    }
    return HttpClient(Darwin) {
        engine { configureIosSession() }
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
}

/**
 * Разрешает `NSURLSession` дожидаться появления сети вместо мгновенного `-1009`/`-1020`,
 * например пока пользователь отвечает на системный диалог iOS о доступе к сети при первом запуске.
 */
private fun DarwinClientEngineConfig.configureIosSession(resourceTimeoutSeconds: Double = 30.0) {
    configureSession {
        setWaitsForConnectivity(true)
        setTimeoutIntervalForResource(resourceTimeoutSeconds)
    }
}
