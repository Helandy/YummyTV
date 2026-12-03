// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.aksor.data.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.isAksorPlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.ExtractedStream
import su.afk.yummy.tv.feature.player.extractor.common.fetchJson
import su.afk.yummy.tv.feature.player.extractor.common.fetchText
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.normalizeUrlScheme
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import java.io.IOException
import java.net.URI
import javax.inject.Inject

internal class AksorExtractor @Inject constructor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    private val PLAYER_ORIGIN = "https://player.aksor.tv"
    private val ACCEPT_LANGUAGE = "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7"
    private val QUALITY_ORDER = listOf("q360", "q480", "q720", "q1080", "q2k", "q4k")

    override fun supports(url: String): Boolean = url.isAksorPlayerUrl()

    override suspend fun extract(
        request: PlayerStreamRequest,
        context: android.content.Context,
    ): PlayerStreamResolveResult =
        extractStream(request.iframeUrl).let { outcome ->
            outcome.stream?.toResolveResult()
                // Сетевой сбой отдаём с типом исключения в префиксе: аналитика узнаёт в нём проблему
                // сети пользователя, а не «потока нет».
                ?: PlayerStreamResolveResult.Failed(outcome.networkFailure ?: "Aksor: no stream found")
        }

    private class Outcome(val stream: ExtractedStream? = null, val networkFailure: String? = null)

    private suspend fun extractStream(iframeUrl: String): Outcome =
        withContext(Dispatchers.IO) {
            var networkFailure: String? = null
            fun noteNetwork(e: Throwable) {
                if (e is IOException) networkFailure = "${e::class.java.simpleName}: ${e.message.orEmpty().take(60)}"
            }
            try {
                val playerUrl = normalizeUrl(iframeUrl)
                val hash = extractHash(playerUrl) ?: run {
                    return@withContext Outcome()
                }
                val headers = streamHeaders()
                val apiUrl = "$PLAYER_ORIGIN/api/video/$hash"

                val qualities = runSuspendCatching {
                    fetchApiQualities(apiUrl, referer = playerUrl)
                }.onFailure(::noteNetwork).getOrNull()

                val streamUrl = qualities?.values?.lastOrNull()
                    ?: runSuspendCatching { fetchFallbackStreamUrl(playerUrl, hash) }
                        .onFailure(::noteNetwork)
                        .getOrNull()
                    ?: return@withContext Outcome(networkFailure = networkFailure)

                Outcome(ExtractedStream(url = streamUrl, headers = headers, qualities = qualities))
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                analyticsTracker.logExtractorFailure(
                    "Aksor",
                    iframeUrl,
                    "unexpected extractor error",
                    e,
                )
                noteNetwork(e)
                Outcome(networkFailure = networkFailure)
            }
        }

    private fun normalizeUrl(url: String): String = normalizeUrlScheme(url.trim())

    private fun extractHash(url: String): String? {
        val segments = URI(url).path
            ?.trim('/')
            ?.split('/')
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val videoIndex = segments.indexOf("video")
        val hash = if (videoIndex >= 0) {
            segments.getOrNull(videoIndex + 1)
        } else {
            segments.lastOrNull()
        }
        return hash?.takeIf { it.isNotBlank() }
    }

    private suspend fun fetchApiQualities(
        apiUrl: String,
        referer: String,
    ): LinkedHashMap<String, String>? =
        httpClient.fetchJson(
            url = apiUrl,
            headers = apiHeaders(referer, accept = "application/json"),
        )
            .optJSONObject("qualities")
            ?.toQualityMap()
            ?.takeIf { it.isNotEmpty() }

    private fun JSONObject.toQualityMap(): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        QUALITY_ORDER.forEach { key ->
            val streamUrl = optString(key)
                .trim()
                .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            if (streamUrl != null) {
                map[qualityLabel(key)] = streamUrl.sanitizeStreamUrl()
            }
        }
        return map
    }

    // Aksor's CDN paths can contain literal spaces (e.g. dubbing folder names like
    // "JAM CLUB"). Browsers auto-encode these, but Android's HTTP stack sends them
    // as-is, which some CDN edges reject with a 404 - so encode them ourselves.
    private fun String.sanitizeStreamUrl(): String =
        if (contains(' ')) replace(" ", "%20") else this

    private fun qualityLabel(key: String): String = when (key) {
        "q2k" -> "2K"
        "q4k" -> "4K"
        else -> "${key.removePrefix("q")}p"
    }

    private fun streamHeaders(): Map<String, String> = mapOf(
        "Origin" to PLAYER_ORIGIN,
        "Referer" to "$PLAYER_ORIGIN/",
        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
        "Accept" to "*/*",
        "Accept-Language" to ACCEPT_LANGUAGE,
        "Sec-Fetch-Dest" to "empty",
        "Sec-Fetch-Mode" to "cors",
        "Sec-Fetch-Site" to "cross-site",
    )

    private fun apiHeaders(referer: String, accept: String): Map<String, String> = mapOf(
        "Referer" to referer,
        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
        "Accept" to accept,
        "Accept-Language" to ACCEPT_LANGUAGE,
    )

    private suspend fun fetchFallbackStreamUrl(playerUrl: String, hash: String): String? {
        val html = httpClient.fetchText(
            url = playerUrl,
            headers = apiHeaders(referer = "https://yani.tv/", accept = "text/html"),
        )
        extractMetaVideoUrl(html)?.let { return it.sanitizeStreamUrl() }

        val scriptUrls = Regex("""<script[^>]+src=["']([^"']+)["']""")
            .findAll(html)
            .map { it.groupValues[1] }
            .map { src ->
                when {
                    src.startsWith("//") -> "https:$src"
                    src.startsWith("/") -> "$PLAYER_ORIGIN$src"
                    src.startsWith("http") -> src
                    else -> "$PLAYER_ORIGIN/$src"
                }
            }
            .toList()

        val apiPath = scriptUrls.firstNotNullOfOrNull { scriptUrl ->
            runSuspendCatching {
                Regex("""["']([^"']*/api)["']""")
                    .find(
                        httpClient.fetchText(
                            url = scriptUrl,
                            headers = apiHeaders(referer = playerUrl, accept = "*/*"),
                        ),
                    )
                    ?.groupValues
                    ?.get(1)
            }.onFailure { e ->
                analyticsTracker.logExtractorFailure(
                    "Aksor",
                    scriptUrl,
                    "failed to inspect player script",
                    e,
                )
            }.getOrNull()
        } ?: run {
            analyticsTracker.logExtractorFailure(
                "Aksor",
                playerUrl,
                "API path was not found in player scripts",
            )
            return null
        }

        val apiUrl = when {
            apiPath.startsWith("http") -> "$apiPath/video/$hash"
            apiPath.startsWith("/") -> "$PLAYER_ORIGIN$apiPath/video/$hash"
            else -> "$PLAYER_ORIGIN/$apiPath/video/$hash"
        }
        val qualities = fetchApiQualities(apiUrl, referer = playerUrl)
        return qualities?.values?.lastOrNull()
    }

    private fun extractMetaVideoUrl(html: String): String? =
        Regex("""<meta[^>]+name=["']video_url["'][^>]+content=["']([^"']+)["']""")
            .find(html)
            ?.groupValues
            ?.get(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.contains("{{") }
}
