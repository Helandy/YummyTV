package su.afk.yummy.tv.core.network.di

import io.ktor.client.HttpClient
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.Logger
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.network.BuildConfig
import su.afk.yummy.tv.core.network.SharedJvmHttpClients
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings

object NetworkModule {

    fun provideJson(): Json = SharedJvmHttpClients.provideJson()

    fun provideOkHttpClient(): OkHttpClient = SharedJvmHttpClients.provideOkHttpClient()

    fun provideStreamingOkHttp(okHttpClient: OkHttpClient): OkHttpClient =
        SharedJvmHttpClients.provideStreamingOkHttp(okHttpClient)

    fun provideDownloadOkHttp(okHttpClient: OkHttpClient): OkHttpClient =
        SharedJvmHttpClients.provideDownloadOkHttp(okHttpClient)

    fun provideAllohaOkHttp(okHttpClient: OkHttpClient): OkHttpClient =
        SharedJvmHttpClients.provideAllohaOkHttp(okHttpClient)

    fun providePlayerResolveClient(okHttpClient: OkHttpClient): HttpClient =
        SharedJvmHttpClients.providePlayerResolveClient(okHttpClient)

    fun provideUnauthenticatedJsonClient(
        okHttpClient: OkHttpClient,
        json: Json,
        logRecordingSettings: AppLogRecordingSettings,
    ): HttpClient =
        SharedJvmHttpClients.provideUnauthenticatedJsonClient(
            okHttpClient = okHttpClient,
            json = json,
            logger = Logger.ANDROID,
            shouldLog = { BuildConfig.DEBUG || logRecordingSettings.isEnabled },
        )

    fun provideKodikHttpClient(okHttpClient: OkHttpClient): HttpClient =
        SharedJvmHttpClients.provideKodikHttpClient(okHttpClient)

    fun provideTorrentHttpClient(okHttpClient: OkHttpClient, json: Json): HttpClient =
        SharedJvmHttpClients.provideTorrentHttpClient(
            okHttpClient = okHttpClient,
            json = json,
            logger = Logger.ANDROID,
            shouldLog = { BuildConfig.DEBUG },
        )
}

interface StaticMirrorNetworkOptionalModule
