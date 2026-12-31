// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.kodik.data.extractor

import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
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
import su.afk.yummy.tv.feature.player.extractor.common.optJsonArray
import su.afk.yummy.tv.feature.player.extractor.common.optJsonObject
import su.afk.yummy.tv.feature.player.extractor.common.optString
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpResponse
import su.afk.yummy.tv.feature.player.extractor.network.streamHeaders
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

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

internal class KodikExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    // Скрипт плеера версионирован в URL, поэтому разобранный из него путь эндпоинта для одного и
    // того же URL не меняется: без кэша каждый resolve качал бы и парсил сотни КБ JS заново.
    private val endpointCacheMutex = Mutex()
    private val endpointPathByScriptUrl = mutableMapOf<String, String>()

    override val reportsOwnProgress: Boolean = true

    private fun errorBodyHint(
        statusCode: Int,
        body: String,
    ): String {
        if (statusCode < 400) return ""
        val text = body.replace(HTML_TAG, " ").replace(WHITESPACE, " ").trim().take(ERROR_BODY_HINT_LENGTH)
        return if (text.isEmpty()) "" else ": \"$text\""
    }

    override fun supports(url: String): Boolean = url.isKodikPlayerUrl()

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult =
        when (val result = extractStream(request.iframeUrl, request.onStatus)) {
            is KodikResult.Stream -> result.toStream()
            is KodikResult.Blocked -> PlayerStreamResolveResult.KodikBlocked(
                message = result.message,
                statusCode = result.statusCode,
            )

            is KodikResult.Failed -> PlayerStreamResolveResult.Failed(result.reason)
        }

    private data class KodikPageParams(
        val urlParamsStr: String,
        val type: String,
        val hash: String,
        val id: String,
        val playerScriptUrl: String,
        val origin: String,
    )

    private sealed interface KodikPageParseResult {
        data class Ok(val params: KodikPageParams) : KodikPageParseResult

        data class Failed(val reason: String) : KodikPageParseResult
    }

    private suspend fun extractStream(
        iframeUrl: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): KodikResult = withContext(Dispatchers.IO) {
        val fullUrl = fixProtocol(iframeUrl)
        try {
            onStatus(PlayerStreamResolveStatus.FetchingPage)
            val (html, cookies) = fetchHtmlWithCookies(fullUrl, referer = "https://yani.tv/")
            onStatus(PlayerStreamResolveStatus.ParsingPage)

            val params = when (val parsed = parseKodikPageParams(html, fullUrl)) {
                is KodikPageParseResult.Ok -> parsed.params
                is KodikPageParseResult.Failed -> return@withContext KodikResult.Failed(parsed.reason)
            }
            val endpointPath = resolveEndpointPath(params.playerScriptUrl, fullUrl, onStatus)
            val endpointUrl = "${params.origin}$endpointPath"
            val postBody = buildKodikPostBody(params)

            onStatus(PlayerStreamResolveStatus.RequestingStream)
            requestAndParseStream(
                endpointUrl = endpointUrl,
                postBody = postBody,
                playerScriptUrl = params.playerScriptUrl,
                referer = fullUrl,
                cookies = cookies,
                onStatus = onStatus,
            )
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
            KodikResult.Failed("${e::class.simpleName ?: "Exception"}: ${e.message.orEmpty()}")
        }
    }

    private fun parseKodikPageParams(
        html: String,
        fullUrl: String,
    ): KodikPageParseResult {
        val flat = html.replace("\n", "").replace("\r", "")
        val urlParamsStr = findRequiredGroup(flat, URL_PARAMS_REGEX, fullUrl, "urlParams were not found")
            ?: return KodikPageParseResult.Failed("urlParams were not found")
        val type = findRequiredGroup(flat, VIDEO_TYPE_REGEX, fullUrl, "video type was not found")
            ?: return KodikPageParseResult.Failed("video type was not found")
        val hash = findRequiredGroup(flat, VIDEO_HASH_REGEX, fullUrl, "video hash was not found")
            ?: return KodikPageParseResult.Failed("video hash was not found")
        val id = findRequiredGroup(flat, VIDEO_ID_REGEX, fullUrl, "video id was not found")
            ?: return KodikPageParseResult.Failed("video id was not found")
        val playerSrc = findRequiredGroup(flat, PLAYER_SCRIPT_REGEX, fullUrl, "player script URL was not found")
            ?: return KodikPageParseResult.Failed("player script URL was not found")

        val urlOrigin = extractUrlOrigin(fullUrl)
        val playerScriptUrl = when {
            playerSrc.startsWith("//") -> "https:$playerSrc"
            playerSrc.startsWith("/") -> "$urlOrigin$playerSrc"
            else -> playerSrc
        }
        return KodikPageParseResult.Ok(
            KodikPageParams(
                urlParamsStr = urlParamsStr,
                type = type,
                hash = hash,
                id = id,
                playerScriptUrl = playerScriptUrl,
                origin = playerScriptUrl.substringBefore("/assets/js/"),
            ),
        )
    }

    private fun findRequiredGroup(
        flat: String,
        regex: Regex,
        fullUrl: String,
        failureReason: String,
    ): String? {
        val value = regex.find(flat)?.groupValues?.get(1)
        if (value == null) {
            analyticsTracker.logExtractorFailure("Kodik", fullUrl, failureReason)
        }
        return value
    }

    private fun extractUrlOrigin(url: String): String {
        val schemeEnd = url.indexOf("://")
        if (schemeEnd < 0) return url
        val afterScheme = url.substring(schemeEnd + 3)
        val slashIdx = afterScheme.indexOf('/')
        return if (slashIdx >= 0) url.substring(0, schemeEnd + 3 + slashIdx) else url
    }

    private suspend fun resolveEndpointPath(
        playerScriptUrl: String,
        referer: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): String {
        val cachedPath = endpointCacheMutex.withLock { endpointPathByScriptUrl[playerScriptUrl] }
        if (cachedPath != null) return cachedPath
        onStatus(PlayerStreamResolveStatus.LoadingPlayerScript)
        val fetched = fetchEndpointPath(playerScriptUrl, referer = referer)
        if (fetched != null) {
            endpointCacheMutex.withLock { endpointPathByScriptUrl[playerScriptUrl] = fetched }
            return fetched
        }
        return DEFAULT_ENDPOINT_PATH
    }

    private fun buildKodikPostBody(params: KodikPageParams): String {
        val urlParams = Json.parseToJsonElement(params.urlParamsStr).jsonObject
        return buildString {
            append("d=").append(enc(urlParams.optString("d")))
            append("&d_sign=").append(enc(urlParams.optString("d_sign")))
            append("&pd=").append(enc(urlParams.optString("pd")))
            append("&pd_sign=").append(enc(urlParams.optString("pd_sign")))
            append("&ref=").append(urlParams.optString("ref"))
            append("&ref_sign=").append(enc(urlParams.optString("ref_sign")))
            append("&bad_user=true")
            append("&cdn_is_working=true")
            append("&type=").append(enc(params.type))
            append("&hash=").append(enc(params.hash))
            append("&id=").append(enc(params.id))
            append("&info=%7B%7D")
        }
    }

    private suspend fun requestAndParseStream(
        endpointUrl: String,
        postBody: String,
        playerScriptUrl: String,
        referer: String,
        cookies: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): KodikResult {
        suspend fun requestEndpoint(): PlayerHttpResponse = try {
            postForm(endpointUrl, postBody, referer = referer, cookies = cookies)
        } catch (e: Exception) {
            endpointCacheMutex.withLock { endpointPathByScriptUrl.remove(playerScriptUrl) }
            throw e
        }

        var response = requestEndpoint()
        if (response.statusCode >= HTTP_SERVER_ERROR) {
            delay(SERVER_ERROR_RETRY_DELAY_MS)
            response = requestEndpoint()
        }
        val responseText = response.body
        val qualities = parseQualityMap(responseText, onStatus)
        val streamUrl = qualities?.values?.lastOrNull()
        return when {
            streamUrl != null -> KodikResult.Stream(
                url = streamUrl,
                qualities = qualities,
                headers = userAgents.streamHeaders(),
            )

            response.statusCode >= HTTP_SERVER_ERROR -> {
                endpointCacheMutex.withLock { endpointPathByScriptUrl.remove(playerScriptUrl) }
                KodikResult.Blocked(
                    message = null,
                    statusCode = response.statusCode,
                )
            }

            else -> {
                endpointCacheMutex.withLock { endpointPathByScriptUrl.remove(playerScriptUrl) }
                analyticsTracker.logExtractorFailure(
                    "Kodik",
                    endpointUrl,
                    "stream URL was not found in endpoint response",
                )
                KodikResult.Failed(
                    "no stream URL in endpoint response: HTTP ${response.statusCode}, " +
                        "${responseText.length} chars" +
                        errorBodyHint(response.statusCode, responseText),
                )
            }
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun fetchEndpointPath(
        playerScriptUrl: String,
        referer: String,
    ): String? {
        val playerScript = fetchHtml(playerScriptUrl, referer = referer)
        return Regex("""atob\("([A-Za-z0-9+/=]+)"\)""").findAll(playerScript)
            .mapNotNull { m ->
                try {
                    val decoded = Base64.Mime.decode(m.groupValues[1]).decodeToString()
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
            val json = Json.parseToJsonElement(response).jsonObject
            val links = json.optJsonObject("links") ?: return null
            val streams = QUALITY_ORDER.mapNotNull { quality ->
                val src = links.optJsonArray(quality.toString())
                    ?.optJsonObject(0)?.optString("src")
                    ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val decoded = if (src.contains("//")) src else decodeKodikSrc(src) ?: return@mapNotNull null
                quality to fixProtocol(decoded)
            }
            onStatus(PlayerStreamResolveStatus.CheckingQualities)
            val resolved = coroutineScope {
                streams.map { (quality, streamUrl) ->
                    async { resolveQualityStreamUrl(streamUrl, quality) }
                }.awaitAll()
            }
            val qualities = LinkedHashMap<String, String>()
            resolved.forEach { if (!qualities.containsKey(it.label)) qualities[it.label] = it.url }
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

    private suspend fun resolveQualityStreamUrl(
        url: String,
        expectedQuality: Int,
    ): QualityStream {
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

    private fun hlsManifestQuality(url: String): Int? = HLS_QUALITY_MANIFEST_PATTERN.find(url)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()

    private fun replaceHlsManifestQuality(
        url: String,
        quality: Int,
    ): String {
        val match = HLS_QUALITY_MANIFEST_PATTERN.find(url) ?: return url
        return url.replaceRange(match.range, "/$quality.mp4:hls:manifest.m3u8")
    }

    private suspend fun isUrlAvailable(url: String): Boolean = runSuspendCatching {
        httpClient.head(url = url, headers = mapOf(HttpHeaderNames.USER_AGENT to userAgents.userAgent)).isSuccess
    }.getOrDefault(false)

    @OptIn(ExperimentalEncodingApi::class)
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
        Base64.Mime.decode(padded).decodeToString()
    } catch (_: Exception) {
        null
    }

    private fun fixProtocol(src: String) = when {
        src.startsWith("//") -> "https:$src"
        src.startsWith("http") -> src
        else -> "https://$src"
    }

    private fun enc(value: String): String = value.encodeURLParameter()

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

    private suspend fun fetchHtml(
        url: String,
        referer: String,
    ): String = httpClient.getText(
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
    ): PlayerHttpResponse = httpClient.postText(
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

    private fun KodikResult.Stream.toStream(): PlayerStreamResolveResult.Stream = PlayerStreamResolveResult.Stream(
        url = url,
        headers = headers,
        qualities = qualities,
    )

    private companion object {
        val QUALITY_ORDER = listOf(240, 360, 480, 720, 1080)
        const val DEFAULT_ENDPOINT_PATH = "/ftor"
        val URL_PARAMS_REGEX = Regex("""\burlParams\s*=\s*'([^']+)'""")
        val VIDEO_TYPE_REGEX = Regex("""\b(?:videoInfo|vInfo)\.type\s*=\s*'([^']+)'""")
        val VIDEO_HASH_REGEX = Regex("""\b(?:videoInfo|vInfo)\.hash\s*=\s*'([^']+)'""")
        val VIDEO_ID_REGEX = Regex("""\b(?:videoInfo|vInfo)\.id\s*=\s*'([^']+)'""")
        val PLAYER_SCRIPT_REGEX = Regex("""src="((?://[^"]+)?/assets/js/app\.player_single[^"]+)"""")
        val HLS_QUALITY_MANIFEST_PATTERN = Regex("""/(\d+)\.mp4:hls:manifest\.m3u8(?=$|[?#])""")
        const val HTTP_SERVER_ERROR = 500
        const val SERVER_ERROR_RETRY_DELAY_MS = 700L
        const val ERROR_BODY_HINT_LENGTH = 80
        val HTML_TAG = Regex("<[^>]+>")
        val WHITESPACE = Regex("""\s+""")
    }
}
