package su.afk.yummy.tv.core.network.yani

import io.ktor.client.HttpClient

/**
 * Платформо-независимый провайдер настроенного Ktor [HttpClient] для запросов к Yani API.
 */
interface YaniClientProvider {
    suspend fun get(): HttpClient
}
