package su.afk.yummy.tv.core.network.yani

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.network.desktopHttpClient
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import java.util.concurrent.atomic.AtomicReference

private const val YANI_API_HOST = "api.yani.tv"

/**
 * Создаёт HTTP-клиент Desktop для API yani с паритетом относительно Android `buildYaniHttpClient`:
 * - `expectSuccess = true`, чтобы 401/403/5xx не декодировались в пустые DTO и не затирали кэш Room;
 * - ретрай GET-запросов при 5xx и сетевых сбоях;
 * - автоматическая подстановка `Authorization: Bearer`, `X-Application` и `Lang` для `api.yani.tv`.
 */
fun buildDesktopYaniHttpClient(
    settingsStore: YaniAccountSettingsStore,
    yaniAuthPreferences: YaniAuthPreferences,
    applicationTokens: Flow<String>,
    initialApplicationToken: String = "",
    fallbackApplicationToken: () -> String = { "" },
    fallbackLanguage: () -> String = { "" },
    scope: CoroutineScope,
    engine: HttpClientEngine? = null,
): HttpClient {
    val cachedToken = AtomicReference("")
    val cachedLang = AtomicReference(YaniContentLanguage.DEFAULT.apiCode)
    val cachedAppToken = AtomicReference(initialApplicationToken.trim())

    scope.launch {
        yaniAuthPreferences.refreshToken.collectLatest { cachedToken.set(it.trim()) }
    }
    scope.launch {
        settingsStore.yaniContentLanguage.collectLatest { cachedLang.set(it.apiCode) }
    }
    scope.launch {
        applicationTokens.collectLatest { cachedAppToken.set(it.trim()) }
    }

    val configure: HttpClientConfig<*>.() -> Unit = {
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 30_000
        }
        configureYaniApi()
        install(
            createClientPlugin("YaniDesktopHeaders") {
                onRequest { request, _ ->
                    if (request.url.host.equals(YANI_API_HOST, ignoreCase = true)) {
                        val appToken = cachedAppToken.get().ifBlank { fallbackApplicationToken().trim() }
                        val lang = cachedLang.get().ifBlank { fallbackLanguage() }
                        request.applyYaniHeaders(appToken, lang, cachedToken.get())
                    }
                }
            },
        )
    }
    return desktopHttpClient(engine, configure)
}
