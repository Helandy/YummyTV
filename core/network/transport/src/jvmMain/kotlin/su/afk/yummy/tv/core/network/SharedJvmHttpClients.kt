package su.afk.yummy.tv.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.network.dns.imageHostFailureMemory
import su.afk.yummy.tv.core.network.dns.imageHostTimeouts
import su.afk.yummy.tv.core.network.dns.imageHostsDns
import su.afk.yummy.tv.core.network.dns.mirrorHostTimeouts
import su.afk.yummy.tv.core.network.progress.ResolveProgressPlugin
import su.afk.yummy.tv.core.network.yani.SensitiveDataMaskingLogger
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthConfig
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthInterceptor

/** Общие фабрики пула `OkHttpClient` и профильных `HttpClient` для Android и Desktop JVM. */
object SharedJvmHttpClients {

    fun provideJson(): Json = YaniApiJson

    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .dns(imageHostsDns())
            .addInterceptor(StaticMirrorAuthInterceptor())
            .addInterceptor(imageHostFailureMemory())
            .addInterceptor(imageHostTimeouts())
            .addInterceptor(mirrorHostTimeouts())
            .build()

    fun provideStreamingOkHttp(okHttpClient: OkHttpClient): OkHttpClient =
        okHttpClient.newBuilder().dispatcher(Dispatcher()).applyTimeouts(NetworkTimeouts.Streaming).build()

    fun provideDownloadOkHttp(okHttpClient: OkHttpClient): OkHttpClient =
        okHttpClient.newBuilder().dispatcher(Dispatcher()).applyTimeouts(NetworkTimeouts.Download).build()

    fun provideAllohaOkHttp(okHttpClient: OkHttpClient): OkHttpClient =
        okHttpClient.newBuilder().dispatcher(Dispatcher()).applyTimeouts(NetworkTimeouts.Alloha).build()

    fun providePlayerResolveClient(okHttpClient: OkHttpClient): HttpClient =
        okHttpKtorClient(okHttpClient, timeouts = NetworkTimeouts.Api) {
            install(ResolveProgressPlugin)
        }

    fun provideKodikHttpClient(okHttpClient: OkHttpClient): HttpClient =
        okHttpKtorClient(okHttpClient, allowRequestTimeouts = true)

    fun provideUnauthenticatedJsonClient(
        okHttpClient: OkHttpClient,
        json: Json = YaniApiJson,
        logger: Logger? = null,
        shouldLog: () -> Boolean = { false },
    ): HttpClient =
        okHttpKtorClient(okHttpClient, timeouts = NetworkTimeouts.Api) {
            install(ContentNegotiation) { json(json) }
            if (logger != null) {
                install(Logging) {
                    this.logger = SensitiveDataMaskingLogger(logger)
                    level = LogLevel.BODY
                    filter { request ->
                        shouldLog() &&
                            !request.url.host.endsWith("github.com") &&
                            !request.url.host.endsWith("githubusercontent.com")
                    }
                    sanitizeHeader { header ->
                        header.equals(HttpHeaders.Authorization, ignoreCase = true) ||
                            header.startsWith("X-Sig", ignoreCase = true) ||
                            StaticMirrorAuthConfig.headerName?.let { header.equals(it, ignoreCase = true) } == true
                    }
                }
            }
        }

    fun provideTorrentHttpClient(
        okHttpClient: OkHttpClient,
        json: Json = YaniApiJson,
        logger: Logger? = null,
        shouldLog: () -> Boolean = { false },
    ): HttpClient =
        okHttpKtorClient(okHttpClient, timeouts = NetworkTimeouts.Api) {
            install(ContentNegotiation) { json(json) }
            if (logger != null) {
                install(Logging) {
                    this.logger = SensitiveDataMaskingLogger(logger)
                    level = LogLevel.INFO
                    filter { shouldLog() }
                }
            }
        }
}
