// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.kodik.data.extractor

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.isKodikPlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.core.utils.network.RU_ACCEPT_LANGUAGE
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpResponse
import su.afk.yummy.tv.feature.player.extractor.network.streamHeaders
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

internal sealed interface KodikResult {
    data class Stream(
        val url: String,
        val qualities: LinkedHashMap<String, String>? = null,
        val headers: Map<String, String>,
    ) : KodikResult

    data class Blocked(
        val message: String?,
        val statusCode: Int?,
    ) : KodikResult

    /** [reason] — технический шаг, на котором экстрактор отказал (для аналитики). */
    data class Failed(val reason: String) : KodikResult
}

@Singleton
internal class KodikExtractor @Inject constructor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    // Скрипт плеера версионирован в URL, поэтому разобранный из него путь эндпоинта для одного и
    // того же URL не меняется: без кэша каждый resolve качал бы и парсил сотни КБ JS заново.
    private val endpointPathByScriptUrl = ConcurrentHashMap<String, String>()

    private val QUALITY_ORDER = listOf(240, 360, 480, 720, 1080)
    private val DEFAULT_ENDPOINT_PATH = "/ftor"
    private val HLS_QUALITY_MANIFEST_PATTERN =
        Regex("""/(\d+)\.mp4:hls:manifest\.m3u8(?=$|[?#])""")

    override val reportsOwnProgress: Boolean = true

    private val HTTP_SERVER_ERROR = 500
    private val SERVER_ERROR_RETRY_DELAY_MS = 700L
    private val ERROR_BODY_HINT_LENGTH = 80
    private val HTML_TAG = Regex("<[^>]+>")
    private val WHITESPACE = Regex("\\s+")

    /**
     * Начало тела при HTTP-ошибке эндпоинта: по длине в 627 символов нельзя понять, что отвечает Kodik.
     * Для успешного ответа без ссылок текст не нужен (там своя причина), поэтому только для статусов 400+.
     */
    private fun errorBodyHint(statusCode: Int, body: String): String {
        if (statusCode < 400) return ""
        val text = body.replace(HTML_TAG, " ").replace(WHITESPACE, " ").trim().take(ERROR_BODY_HINT_LENGTH)
        return if (text.isEmpty()) "" else ": \"$text\""
    }

    override fun supports(url: String): Boolean = url.isKodikPlayerUrl()

    override suspend fun extract(
        request: PlayerStreamRequest,
        context: android.content.Context,
    ): PlayerStreamResolveResult =
        when (val result = extractStream(request.iframeUrl, request.onStatus)) {
            is KodikResult.Stream -> result.toStream()
            is KodikResult.Blocked -> PlayerStreamResolveResult.KodikBlocked(
                message = result.message,
                statusCode = result.statusCode,
            )

            is KodikResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }

    private suspend fun extractStream(
        iframeUrl: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): KodikResult =
        withContext(Dispatchers.IO) {
            val fullUrl = when {
                iframeUrl.startsWith("//") -> "https:$iframeUrl"
                iframeUrl.startsWith("http") -> iframeUrl
                else -> "https://$iframeUrl"
            }
            try {
                onStatus(PlayerStreamResolveStatus.FetchingPage)
                // Cookies from the page load are required for /ftor auth
                val (html, cookies) = fetchHtmlWithCookies(fullUrl, referer = "https://yani.tv/")
                onStatus(PlayerStreamResolveStatus.ParsingPage)
                val flat = html.replace("\n", "").replace("\r", "")

                val urlParamsStr = Regex("""\burlParams\s*=\s*'([^']+)'""").find(flat)
                    ?.groupValues?.get(1) ?: run {
                    analyticsTracker.logExtractorFailure("Kodik", fullUrl, "urlParams were not found")
                    return@withContext KodikResult.Failed("urlParams were not found")
                }
                val type = Regex("""\b(?:videoInfo|vInfo)\.type\s*=\s*'([^']+)'""").find(flat)
                    ?.groupValues?.get(1) ?: run {
                    analyticsTracker.logExtractorFailure("Kodik", fullUrl, "video type was not found")
                    return@withContext KodikResult.Failed("video type was not found")
                }
                val hash = Regex("""\b(?:videoInfo|vInfo)\.hash\s*=\s*'([^']+)'""").find(flat)
                    ?.groupValues?.get(1) ?: run {
                    analyticsTracker.logExtractorFailure("Kodik", fullUrl, "video hash was not found")
                    return@withContext KodikResult.Failed("video hash was not found")
                }
                val id = Regex("""\b(?:videoInfo|vInfo)\.id\s*=\s*'([^']+)'""").find(flat)
                    ?.groupValues?.get(1) ?: run {
                    analyticsTracker.logExtractorFailure("Kodik", fullUrl, "video id was not found")
                    return@withContext KodikResult.Failed("video id was not found")
                }

                val playerSrc = Regex("""src="((?://[^"]+)?/assets/js/app\.player_single[^"]+)"""")
                    .find(flat)?.groupValues?.get(1) ?: run {
                    analyticsTracker.logExtractorFailure("Kodik", fullUrl, "player script URL was not found")
                    return@withContext KodikResult.Failed("player script URL was not found")
                }

                // Derive origin from fullUrl so relative paths (/assets/js/...) work too
                val urlOrigin = fullUrl.let { url ->
                    val schemeEnd = url.indexOf("://")
                    if (schemeEnd >= 0) {
                        val afterScheme = url.substring(schemeEnd + 3)
                        val slashIdx = afterScheme.indexOf('/')
                        if (slashIdx >= 0) url.substring(0, schemeEnd + 3 + slashIdx) else url
                    } else {
                        url
                    }
                }
                val playerScriptUrl = when {
                    playerSrc.startsWith("//") -> "https:$playerSrc"
                    playerSrc.startsWith("/") -> "$urlOrigin$playerSrc"
                    else -> playerSrc
                }
                val origin = playerScriptUrl.substringBefore("/assets/js/")

                val endpointPath = endpointPathByScriptUrl[playerScriptUrl]
                    ?: run {
                        onStatus(PlayerStreamResolveStatus.LoadingPlayerScript)
                        fetchEndpointPath(playerScriptUrl, referer = fullUrl)
                    }
                        ?.also { endpointPathByScriptUrl[playerScriptUrl] = it }
                    ?: DEFAULT_ENDPOINT_PATH

                val endpointUrl = "$origin$endpointPath"

                val urlParams = JSONObject(urlParamsStr)
                val postBody = buildString {
                    append("d=").append(enc(urlParams.optString("d")))
                    append("&d_sign=").append(enc(urlParams.optString("d_sign")))
                    append("&pd=").append(enc(urlParams.optString("pd")))
                    append("&pd_sign=").append(enc(urlParams.optString("pd_sign")))
                    // ref is already URL-encoded in the JSON (e.g. "https%3A%2F%2F..."), use as-is
                    append("&ref=").append(urlParams.optString("ref"))
                    append("&ref_sign=").append(enc(urlParams.optString("ref_sign")))
                    append("&bad_user=true")
                    append("&cdn_is_working=true")
                    append("&type=").append(enc(type))
                    append("&hash=").append(enc(hash))
                    append("&id=").append(enc(id))
                    append("&info=%7B%7D")
                }

                onStatus(PlayerStreamResolveStatus.RequestingStream)
                suspend fun requestEndpoint(): PlayerHttpResponse = try {
                    postForm(endpointUrl, postBody, referer = fullUrl, cookies = cookies)
                } catch (e: Exception) {
                    endpointPathByScriptUrl.remove(playerScriptUrl)
                    throw e
                }

                var response = requestEndpoint()
                if (response.statusCode >= HTTP_SERVER_ERROR) {
                    // Кратковременные 5xx у Kodik: те же серии через секунду отдают ссылки, один быстрый повтор их снимает.
                    delay(SERVER_ERROR_RETRY_DELAY_MS)
                    response = requestEndpoint()
                }
                val responseText = response.body

                val qualities = parseQualityMap(responseText, onStatus)
                val streamUrl = qualities?.values?.lastOrNull()
                if (streamUrl != null) {
                    KodikResult.Stream(
                        url = streamUrl,
                        qualities = qualities,
                        headers = userAgents.streamHeaders(),
                    )
                } else if (response.statusCode >= HTTP_SERVER_ERROR) {
                    // Устойчивый 5xx на эндпоинте (например, «Error Кэш: Ошибка манифеста») — сбой
                    // на стороне Kodik, а не ошибка парсера; отдаём так же, как 5xx самой страницы.
                    endpointPathByScriptUrl.remove(playerScriptUrl)
                    KodikResult.Blocked(
                        message = null,
                        statusCode = response.statusCode,
                    )
                } else {
                    // Путь эндпоинта мог устареть на стороне Kodik — следующий resolve перечитает
                    // скрипт плеера.
                    endpointPathByScriptUrl.remove(playerScriptUrl)
                    analyticsTracker.logExtractorFailure(
                        "Kodik",
                        endpointUrl,
                        "stream URL was not found in endpoint response",
                    )
                    KodikResult.Failed(
                        "no stream URL in endpoint response: HTTP ${response.statusCode}, ${responseText.length} chars" +
                            errorBodyHint(response.statusCode, responseText),
                    )
                }
            } catch (e: KodikBlockedException) {
                KodikResult.Blocked(
                    message = e.message,
                    statusCode = e.statusCode,
                )
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                analyticsTracker.logExtractorFailure(
                    "Kodik",
                    fullUrl,
                    "unexpected extractor error",
                    e,
                )
                KodikResult.Failed("${e::class.java.simpleName}: ${e.message.orEmpty()}")
            }
        }

    /**
     * Kodik encodes the endpoint path as base64 inside atob("...") in the player script.
     * Null when nothing was decoded — such a result is not cached.
     */
    private suspend fun fetchEndpointPath(playerScriptUrl: String, referer: String): String? {
        val playerScript = fetchHtml(playerScriptUrl, referer = referer)
        return Regex("""atob\("([A-Za-z0-9+/=]+)"\)""").findAll(playerScript)
            .mapNotNull { m ->
                try {
                    val decoded = String(Base64.decode(m.groupValues[1], Base64.DEFAULT))
                    decoded.takeIf { it.startsWith("/") && !decoded.startsWith("//") && decoded.length <= 10 }
                } catch (_: Exception) {
                    null
                }
            }
            .firstOrNull()
    }

    private suspend fun parseQualityMap(
        response: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): LinkedHashMap<String, String>? {
        return try {
            onStatus(PlayerStreamResolveStatus.DecodingLinks)
            val json = JSONObject(response)
            val links = json.optJSONObject("links") ?: return null
            val streams = QUALITY_ORDER.mapNotNull { quality ->
                val src = links.optJSONArray(quality.toString())
                    ?.optJSONObject(0)?.optString("src")
                    ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                // src without "//" is ROT18+base64 encoded
                val decoded = if (src.contains("//")) src else decodeKodikSrc(src) ?: return@mapNotNull null
                quality to fixProtocol(decoded)
            }
            onStatus(PlayerStreamResolveStatus.CheckingQualities)
            // HEAD-проверки качеств независимы — параллельно, но порядок качеств сохраняется.
            val resolved = coroutineScope {
                streams.map { (quality, streamUrl) ->
                    async { resolveQualityStreamUrl(streamUrl, quality) }
                }.awaitAll()
            }
            val qualities = LinkedHashMap<String, String>()
            resolved.forEach { qualities.putIfAbsent(it.label, it.url) }
            qualities.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            null
        }
    }

    private data class QualityStream(
        val label: String,
        val url: String,
    )

    private suspend fun resolveQualityStreamUrl(url: String, expectedQuality: Int): QualityStream {
        val actualQuality =
            hlsManifestQuality(url) ?: return QualityStream("${expectedQuality}p", url)
        if (actualQuality == expectedQuality) return QualityStream("${expectedQuality}p", url)

        if (expectedQuality > actualQuality) {
            val repairedUrl = replaceHlsManifestQuality(url, expectedQuality)
            if (repairedUrl != url && isUrlAvailable(repairedUrl)) {
                return QualityStream("${expectedQuality}p", repairedUrl)
            }
        }

        return QualityStream("${actualQuality}p", url)
    }

    private fun hlsManifestQuality(url: String): Int? =
        HLS_QUALITY_MANIFEST_PATTERN.find(url)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()

    private fun replaceHlsManifestQuality(url: String, quality: Int): String {
        val match = HLS_QUALITY_MANIFEST_PATTERN.find(url) ?: return url
        return url.replaceRange(match.range, "/$quality.mp4:hls:manifest.m3u8")
    }

    private suspend fun isUrlAvailable(url: String): Boolean =
        runSuspendCatching {
            httpClient.head(url = url, headers = mapOf(HttpHeaderNames.USER_AGENT to userAgents.userAgent)).isSuccess
        }.getOrDefault(false)

    // Stream URLs from /ftor are encoded: ROT18 applied to letters, then base64 decoded
    private fun decodeKodikSrc(src: String): String? = try {
        val rotated = src.map { c ->
            if (c.isLetter()) {
                val shifted = c.code + 18
                val limit = if (c <= 'Z') 90 else 122
                if (shifted <= limit) shifted.toChar() else (shifted - 26).toChar()
            } else {
                c
            }
        }.joinToString("")
        val padded = rotated + "=".repeat((4 - rotated.length % 4) % 4)
        String(Base64.decode(padded, Base64.DEFAULT))
    } catch (_: Exception) {
        null
    }

    private fun fixProtocol(src: String) = when {
        src.startsWith("//") -> "https:$src"
        src.startsWith("http") -> src
        else -> "https://$src"
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private suspend fun fetchHtmlWithCookies(
        url: String,
        referer: String,
    ): Pair<String, String> {
        val response = httpClient.getText(
            url = url,
            headers = mapOf(
                "Referer" to referer,
                HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                "Accept-Language" to RU_ACCEPT_LANGUAGE,
            ),
        )
        if (!response.isSuccess) {
            throw KodikBlockedException(
                message = parseErrorMessage(response.body),
                statusCode = response.statusCode,
            )
        }
        return response.body to response.setCookieHeader
    }

    private fun parseErrorMessage(html: String): String? =
        Regex("""<div[^>]+class=["']message["'][^>]*>([^<]+)<""").find(html)
            ?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }

    private suspend fun fetchHtml(url: String, referer: String): String =
        httpClient.getText(
            url = url,
            headers = mapOf(
                "Referer" to referer,
                HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                "Accept-Language" to RU_ACCEPT_LANGUAGE,
            ),
        ).body

    private suspend fun postForm(
        url: String,
        body: String,
        referer: String,
        cookies: String,
    ): PlayerHttpResponse =
        httpClient.postText(
            url = url,
            body = body,
            headers = buildMap {
                put("Referer", referer)
                put(HttpHeaderNames.USER_AGENT, userAgents.userAgent)
                put("Content-Type", "application/x-www-form-urlencoded")
                put("X-Requested-With", "XMLHttpRequest")
                if (cookies.isNotEmpty()) put("Cookie", cookies)
            },
        )

    private fun KodikResult.Stream.toStream(): PlayerStreamResolveResult.Stream =
        PlayerStreamResolveResult.Stream(
            url = url,
            headers = headers,
            qualities = qualities,
        )
}
