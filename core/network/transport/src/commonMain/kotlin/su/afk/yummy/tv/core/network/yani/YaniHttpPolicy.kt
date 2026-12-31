package su.afk.yummy.tv.core.network.yani

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException

const val YANI_APPLICATION_HEADER = "X-Application"

/** Ошибки API должны прерывать обновление кэша. Повторять безопасно только GET. */
fun HttpClientConfig<*>.configureYaniApi() {
    expectSuccess = true
    install(HttpRequestRetry) {
        maxRetries = 1
        retryIf { request, response ->
            request.method == HttpMethod.Get && response.status.value in 500..599
        }
        retryOnExceptionIf { request, cause ->
            request.method == HttpMethod.Get &&
                cause !is CancellationException &&
                // 4xx и таймаут запроса повторять бессмысленно: ответ не изменится, а спиннер вырастет.
                cause !is ClientRequestException &&
                cause !is HttpRequestTimeoutException
        }
        delayMillis { retry -> 500L * retry }
    }
    install(ContentNegotiation) {
        json(YaniApiJson)
    }
}

/** Вызывается после проверки хоста API. Явный токен запроса имеет приоритет. */
fun HttpRequestBuilder.applyYaniHeaders(
    applicationToken: String,
    language: String,
    refreshToken: String,
) {
    if (applicationToken.isNotBlank()) headers[YANI_APPLICATION_HEADER] = applicationToken
    if (language.isNotBlank()) headers["Lang"] = language
    if (refreshToken.isNotBlank() && headers[HttpHeaders.Authorization].isNullOrBlank()) {
        headers[HttpHeaders.Authorization] = "Bearer $refreshToken"
    }
}
