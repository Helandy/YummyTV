// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.zedfilm.data.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.isZedfilmPlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.core.utils.network.RU_ACCEPT_LANGUAGE
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.ExtractedStream
import su.afk.yummy.tv.feature.player.extractor.common.hasKnownUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.normalizeUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.optStringOrNull
import su.afk.yummy.tv.feature.player.extractor.common.orderQualityMap
import su.afk.yummy.tv.feature.player.extractor.common.resolveRelativeUrl
import su.afk.yummy.tv.feature.player.extractor.common.withAutoQualityLabel
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

internal class ZedfilmExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    private val ZEDFILM_ORIGIN = "https://zedfilm.ru"
    private val HLAMER_ORIGIN = "https://hlamer.ru"
    private val YANI_REFERER = "https://yani.tv/"

    private val STREAM_URL_PATTERNS = listOf(
        Regex("(?i)https?:\\\\?/\\\\?/[^\"'\\s<>]+\\.(?:mpd|m3u8|mp4)[^\"'\\s<>]*"),
        Regex("(?i)//[^\"'\\s<>]+\\.(?:mpd|m3u8|mp4)[^\"'\\s<>]*"),
        Regex("(?i)\\b(?:file|src|source|url|hls|dash)\\b\\s*[:=]\\s*['\"]([^'\"]+\\.(?:mpd|m3u8|mp4)[^'\"]*)['\"]"),
        Regex("(?i)<source[^>]+src=['\"]([^'\"]+\\.(?:mpd|m3u8|mp4)[^'\"]*)['\"]"),
    )

    private val VIDEO_INIT_PATTERN = Regex("""(?i)video_Init\(\s*['"]([^'"]+)['"]""")
    private val QUALITY_FROM_TEXT = Regex("(?i)(?<!\\d)(2160|1440|1080|720|480|360|240|144)(?!\\d)p?")
    private val URL_ORIGIN_PATTERN = Regex("^(?:https?:)?//[^/?#]+")
    private val AD_URL_TOKENS = setOf("ads", "ima")
    private val AD_HOST_MARKERS = listOf("doubleclick", "yandex")

    override fun supports(url: String): Boolean = url.isZedfilmPlayerUrl()

    override suspend fun extract(
        request: PlayerStreamRequest,
    ): PlayerStreamResolveResult =
        withContext(Dispatchers.IO) {
            extractStatic(normalizeUrl(request.iframeUrl), request.autoQualityLabel)
        }?.toResolveResult() ?: PlayerStreamResolveResult.Failed("Zedfilm: no stream found")

    private suspend fun extractStatic(
        playerUrl: String,
        autoQualityLabel: String,
    ): ExtractedStream? {
        val html = runSuspendCatching { fetchIframeHtml(playerUrl) }
            .getOrElse {
                analyticsTracker.logExtractorFailure(
                    "Zedfilm",
                    playerUrl,
                    "failed to load iframe page",
                    it
                )
                return null
            }
        val candidates = collectCandidates(html, playerUrl)
        if (candidates.isEmpty()) {
            analyticsTracker.logExtractorFailure(
                "Zedfilm",
                playerUrl,
                "no stream URLs found in iframe page"
            )
            return null
        }

        val qualities = orderQualityMap(candidates)
            .withAutoQualityLabel(autoQualityLabel)
        return ExtractedStream(
            url = qualities.values.last(),
            headers = streamHeaders(playerUrl),
            qualities = qualities.takeIf { it.size > 1 },
        )
    }

    private fun collectCandidates(html: String, baseUrl: String): LinkedHashMap<String, String> {
        val candidates = LinkedHashMap<String, String>()
        val payload = normalizePayload(html)
        collectVideoInitCandidates(payload, baseUrl).forEach { (quality, url) ->
            candidates[quality] = url
        }
        STREAM_URL_PATTERNS.forEach { pattern ->
            pattern.findAll(payload).forEach { match ->
                val raw = match.groupValues.getOrNull(1)
                    ?.takeIf { it.isNotBlank() }
                    ?: match.value
                val url = normalizeEscapedUrl(normalizeUrl(raw, baseUrl))
                if (isStreamUrl(url)) {
                    candidates[qualityLabelFromText(raw)] = url
                }
            }
        }
        return candidates
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun collectVideoInitCandidates(
        html: String,
        baseUrl: String,
    ): LinkedHashMap<String, String> {
        val encoded = VIDEO_INIT_PATTERN.find(html)
            ?.groupValues
            ?.getOrNull(1)
            ?.takeIf { it.isNotBlank() }
            ?: return linkedMapOf()

        val json = runCatching {
            Base64.Mime.decode(encoded).decodeToString()
        }.getOrElse {
            analyticsTracker.logExtractorFailure(
                "Zedfilm",
                baseUrl,
                "failed to decode video_Init payload",
                it
            )
            return linkedMapOf()
        }
        val data = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrElse {
            analyticsTracker.logExtractorFailure(
                "Zedfilm",
                baseUrl,
                "failed to parse video_Init payload",
                it
            )
            return linkedMapOf()
        }

        val primaryUrl = data.optStringOrNull("url")
            ?.let { normalizeUrl(it, baseUrl) }
            ?.takeIf(::isStreamUrl)
        val fallbackUrl = data.optStringOrNull("url2")
            ?.let { normalizeUrl(it, baseUrl) }
            ?.takeIf(::isStreamUrl)
        val streamUrl = primaryUrl ?: fallbackUrl

        return streamUrl
            ?.let { linkedMapOf(qualityLabelFromText(it) to it) }
            ?: linkedMapOf()
    }

    private fun isStreamUrl(url: String): Boolean {
        val lowered = url.lowercase()
        val isMedia = lowered.contains(".mpd") || lowered.contains(".m3u8") || lowered.contains(".mp4")
        if (!isMedia) return false
        if (AD_HOST_MARKERS.any(lowered::contains)) return false
        return lowered.split(Regex("[^a-z0-9]+")).none { it in AD_URL_TOKENS }
    }

    private fun qualityLabelFromText(text: String): String =
        QUALITY_FROM_TEXT.find(text.replace(URL_ORIGIN_PATTERN, ""))
            ?.groupValues
            ?.getOrNull(1)
            ?.let { "${it}p" }
            ?: "auto"

    private fun normalizePayload(payload: String): String =
        payload
            .replace("\\/", "/")
            .replace("&amp;", "&")
            .replace("\\u0026", "&")

    private fun normalizeEscapedUrl(url: String): String =
        normalizePayload(url).trim().trim('"').trim('\'')

    private fun normalizeUrl(url: String, baseUrl: String = ""): String {
        val trimmed = normalizeEscapedUrl(url)
        if (trimmed.isBlank()) return ""

        return when {
            trimmed.hasKnownUrlScheme() -> normalizeUrlScheme(trimmed)
            trimmed.startsWith("/") -> "$HLAMER_ORIGIN$trimmed"
            else -> resolveRelativeUrl(trimmed, baseUrl) { "$ZEDFILM_ORIGIN/$trimmed" }
        }
    }

    private fun streamHeaders(referer: String): Map<String, String> = mapOf(
        "Referer" to referer,
        "Origin" to HLAMER_ORIGIN,
        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
    )

    private suspend fun fetchIframeHtml(url: String): String =
        httpClient.getText(
            url = url,
            headers = mapOf(
                "Referer" to YANI_REFERER,
                "Origin" to HLAMER_ORIGIN,
                HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                "Accept-Language" to RU_ACCEPT_LANGUAGE,
                "Accept-Encoding" to "gzip",
            ),
        ).body("windows-1251")
}
