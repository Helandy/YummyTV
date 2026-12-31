// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.core.network.yani

import io.ktor.client.HttpClient
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.model.settings.ImageFormatSupport
import su.afk.yummy.tv.core.network.BuildConfig
import su.afk.yummy.tv.core.network.NetworkTimeouts
import su.afk.yummy.tv.core.network.okHttpKtorClient
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings

fun buildYaniHttpClient(
    settingsStore: YaniAccountSettingsStore,
    yaniAuthPreferences: YaniAuthPreferences,
    okHttpClient: OkHttpClient,
    scope: CoroutineScope,
    apiConfig: YaniApiConfig,
    logRecordingSettings: AppLogRecordingSettings,
    imageFormatSupport: ImageFormatSupport,
    contactTracker: YaniContactTracker = YaniContactTracker(),
    quotaTracker: YaniQuotaTracker = YaniQuotaTracker(),
): HttpClient {
    val headerCache = YaniRequestHeaderCache(settingsStore, yaniAuthPreferences, imageFormatSupport, scope)

    return okHttpKtorClient(okHttpClient, timeouts = NetworkTimeouts.Yani) {
        configureYaniApi()
        install(
            createClientPlugin("YaniApplicationHeader") {
                onRequest { request, _ ->
                    if (request.url.host == YANI_API_HOST) {
                        // ContentNegotiation шлёт один `Accept: application/json`, и yani подменяет картинки на
                        // JPEG (в `mega` приходит `posters/full`). Нужные форматы добавляем по документации yani.
                        headerCache.imageAccept()?.let { request.headers.append(HttpHeaders.Accept, it) }
                        headerCache.applyTo(request)
                        // Подмена адреса после проверки хоста выше: заголовки нужны только API yani.
                        apiConfig.override?.let {
                            request.url.host = it.host
                            request.url.port = it.port
                        }
                    }
                }
            },
        )
        // Ответ yani (любой статус < 500) — признак, что он жив: плановая чистка кэша ждёт его ([YaniContactTracker]).
        install(
            createClientPlugin("YaniContactTracker") {
                onResponse { response ->
                    val host = response.call.request.url.host
                    if (host == YANI_API_HOST || host == apiConfig.override?.host) {
                        contactTracker.onResponse(response.status.value)
                        quotaTracker.onResponseHeaders(response.headers)
                    }
                }
            },
        )
        // В release логируем, только пока пользователь включил запись логов: тело больших ответов
        // (например, /videos длинных тайтлов ~5 МБ) Ktor целиком читает в строку и режет на записи logcat,
        // это секунды и GC-шторм. filter считается на каждый вызов, при false тело не читается.
        // Секреты маскирует SensitiveDataMaskingLogger, заголовки авторизации скрыты sanitizeHeader.
        install(Logging) {
            logger = SensitiveDataMaskingLogger(Logger.ANDROID)
            level = LogLevel.BODY
            filter { BuildConfig.DEBUG || logRecordingSettings.isEnabled }
            sanitizeHeader { header ->
                header.equals(HttpHeaders.Authorization, ignoreCase = true) ||
                    header.equals(HttpHeaders.Cookie, ignoreCase = true) ||
                    header.equals(HttpHeaders.SetCookie, ignoreCase = true) ||
                    header.equals(YANI_APPLICATION_HEADER, ignoreCase = true)
            }
        }
    }
}
