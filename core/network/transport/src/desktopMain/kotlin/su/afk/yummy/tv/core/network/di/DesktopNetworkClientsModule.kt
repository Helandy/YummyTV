package su.afk.yummy.tv.core.network.di

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.network.SharedJvmHttpClients

/** Регистрирует общий пул OkHttp и именованные Ktor-клиенты для видеоисточников и экстракторов на Desktop. */
val desktopSharedHttpClientsModule = module {
    single<Json> { SharedJvmHttpClients.provideJson() }
    single<OkHttpClient> { SharedJvmHttpClients.provideOkHttpClient() }
    single<OkHttpClient>(named("StreamingOkHttp")) { SharedJvmHttpClients.provideStreamingOkHttp(get()) }
    single<OkHttpClient>(named("DownloadOkHttp")) { SharedJvmHttpClients.provideDownloadOkHttp(get()) }
    single<OkHttpClient>(named("AllohaOkHttp")) { SharedJvmHttpClients.provideAllohaOkHttp(get()) }
    single<HttpClient>(named("PlayerResolveClient")) {
        SharedJvmHttpClients.providePlayerResolveClient(get())
    } onClose { it?.close() }
    single<HttpClient>(named("UnauthenticatedJsonClient")) {
        SharedJvmHttpClients.provideUnauthenticatedJsonClient(get(), get())
    } onClose { it?.close() }
    single<HttpClient>(named("KodikHttpClient")) {
        SharedJvmHttpClients.provideKodikHttpClient(get())
    } onClose { it?.close() }
    single<HttpClient>(named("TorrentHttpClient")) {
        SharedJvmHttpClients.provideTorrentHttpClient(get(), get())
    } onClose { it?.close() }
}
