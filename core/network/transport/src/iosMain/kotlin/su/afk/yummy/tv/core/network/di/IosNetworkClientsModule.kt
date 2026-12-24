package su.afk.yummy.tv.core.network.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.network.connectivity.IosConnectivity
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.YaniApiJson

/**
 * Базовый Ktor Darwin HTTP-клиент и мониторинг сети для iOS.
 */
fun iosNetworkClientsModule(): Module = module {
    single<NetworkConnectivityMonitor> { IosConnectivity() }
    single<HttpClient> {
        HttpClient(Darwin) {
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 30_000
            }
            install(ContentNegotiation) {
                json(YaniApiJson)
            }
        }
    } onClose { it?.close() }
}
