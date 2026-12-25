package su.afk.yummy.tv.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import su.afk.yummy.tv.core.network.yani.YaniApiJson

/** Движок выбирается по зависимости целевой платформы. Клиент живёт до закрытия приложения. */
fun platformClient(): HttpClient = HttpClient {
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 30_000
    }
    install(ContentNegotiation) {
        json(YaniApiJson)
    }
}
