package su.afk.yummy.tv.desktop.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.network.desktopHttpClient
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import java.util.concurrent.atomic.AtomicReference

private const val YANI_API_HOST = "api.yani.tv"
private const val YANI_APPLICATION_HEADER = "X-Application"
private const val YANI_LANGUAGE_HEADER = "Lang"
private const val YANI_AUTHORIZATION_PREFIX = "Bearer "

/**
 * Создаёт HTTP-клиент Desktop для API yani с паритетом относительно Android `buildYaniHttpClient`:
 * - `expectSuccess = true`, чтобы 401/403/5xx не декодировались в пустые DTO и не затирали кэш Room;
 * - ретрай GET-запросов при 5xx и сетевых сбоях;
 * - автоматическая подстановка `Authorization: Bearer`, `X-Application` и `Lang` для `api.yani.tv`.
 */
fun buildDesktopYaniHttpClient(
    settingsStore: YaniAccountSettingsStore,
    yaniAuthPreferences: YaniAuthPreferences,
    clientSettings: ClientSettingsRepository,
    scope: CoroutineScope,
    engine: HttpClientEngine? = null,
): HttpClient {
    val cachedToken = AtomicReference("")
    val cachedLang = AtomicReference(YaniContentLanguage.DEFAULT.apiCode)
    val cachedAppToken = AtomicReference(clientSettings.state.value.applicationToken.trim())

    scope.launch {
        yaniAuthPreferences.refreshToken.collectLatest { cachedToken.set(it.trim()) }
    }
    scope.launch {
        settingsStore.yaniContentLanguage.collectLatest { cachedLang.set(it.apiCode) }
    }
    scope.launch {
        clientSettings.state.collectLatest { cachedAppToken.set(it.applicationToken.trim()) }
    }

    val configure: HttpClientConfig<*>.() -> Unit = {
        expectSuccess = true
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 30_000
        }
        install(HttpRequestRetry) {
            maxRetries = 1
            retryIf { request, response ->
                request.method == HttpMethod.Get && response.status.value in 500..599
            }
            retryOnExceptionIf { request, cause ->
                request.method == HttpMethod.Get &&
                    cause !is CancellationException &&
                    cause !is ClientRequestException &&
                    cause !is HttpRequestTimeoutException
            }
            delayMillis { retry -> 500L * retry }
        }
        install(ContentNegotiation) {
            json(YaniApiJson)
        }
        install(
            createClientPlugin("YaniDesktopHeaders") {
                onRequest { request, _ ->
                    if (request.url.host.equals(YANI_API_HOST, ignoreCase = true)) {
                        val appToken = cachedAppToken.get().ifBlank { clientSettings.state.value.applicationToken.trim() }
                        if (appToken.isNotBlank()) {
                            request.headers.remove(YANI_APPLICATION_HEADER)
                            request.headers.append(YANI_APPLICATION_HEADER, appToken)
                        }
                        val lang = cachedLang.get().ifBlank { clientSettings.state.value.language }
                        if (lang.isNotBlank()) {
                            request.headers.remove(YANI_LANGUAGE_HEADER)
                            request.headers.append(YANI_LANGUAGE_HEADER, lang)
                        }
                        val token = cachedToken.get()
                        if (token.isNotBlank() && request.headers[HttpHeaders.Authorization].isNullOrBlank()) {
                            request.headers.remove(HttpHeaders.Authorization)
                            request.headers.append(HttpHeaders.Authorization, YANI_AUTHORIZATION_PREFIX + token)
                        }
                    }
                }
            },
        )
    }
    return desktopHttpClient(engine, configure)
}
