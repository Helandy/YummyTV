package su.afk.yummy.tv.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Выделенный клиент локальной передачи сессии без заголовков API и переходов на другие адреса. */
fun localAuthHttpClient(json: Json): HttpClient = HttpClient(CIO) {
    expectSuccess = false
    followRedirects = false
    install(HttpTimeout) {
        connectTimeoutMillis = NetworkTimeouts.Lan.connectMs
        requestTimeoutMillis = NetworkTimeouts.Lan.requestMs
    }
    install(ContentNegotiation) { json(json) }
}
