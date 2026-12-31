// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.rutube.data.extractor

import io.ktor.http.Url
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.isRutubePlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.ExtractedStream
import su.afk.yummy.tv.feature.player.extractor.common.fetchText
import su.afk.yummy.tv.feature.player.extractor.common.hasKnownUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.normalizeUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.optJsonObject
import su.afk.yummy.tv.feature.player.extractor.common.optStringOrNull
import su.afk.yummy.tv.feature.player.extractor.common.orderQualityMap
import su.afk.yummy.tv.feature.player.extractor.common.resolveRelativeUrl
import su.afk.yummy.tv.feature.player.extractor.common.withAutoQualityLabel
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

internal class RutubeExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    override fun supports(url: String): Boolean = url.isRutubePlayerUrl()

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult = extractStream(
        iframeUrl = request.iframeUrl,
        autoQualityLabel = request.autoQualityLabel,
    )?.toResolveResult() ?: PlayerStreamResolveResult.Failed("Rutube: no stream found")

    private suspend fun extractStream(
        iframeUrl: String,
        autoQualityLabel: String = "auto",
    ): ExtractedStream? = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeUrl(iframeUrl)

        try {
            val videoId = extractVideoId(normalizedUrl) ?: run {
                analyticsTracker.logExtractorFailure("Rutube", normalizedUrl, "video id not found")
                return@withContext null
            }
            val headers = streamHeaders(normalizedUrl)
            val options = Json.parseToJsonElement(
                httpClient.fetchText(
                    url = "$RUTUBE_ORIGIN/api/play/options/$videoId/?no_404=true",
                    headers = fetchHeaders(normalizedUrl),
                    throwOnFailure = true,
                ),
            ).jsonObject
            val streamUrl = options.optJsonObject("video_balancer")
                ?.let { balancer ->
                    listOf("m3u8", "default").firstNotNullOfOrNull { key ->
                        balancer.optStringOrNull(key)
                    }
                }
                ?: run {
                    analyticsTracker.logExtractorFailure(
                        "Rutube",
                        normalizedUrl,
                        "video_balancer stream not found",
                    )
                    return@withContext null
                }

            val qualities = buildQualityMap(
                streamUrl = streamUrl,
                referer = normalizedUrl,
                autoQualityLabel = autoQualityLabel,
            )

            ExtractedStream(
                url = qualities.values.last(),
                headers = headers,
                qualities = qualities,
            )
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            analyticsTracker.logExtractorFailure(
                "Rutube",
                normalizedUrl,
                "unexpected extractor error",
                e,
            )
            null
        }
    }

    private suspend fun buildQualityMap(
        streamUrl: String,
        referer: String,
        autoQualityLabel: String,
    ): LinkedHashMap<String, String> {
        val candidates = linkedMapOf("auto" to streamUrl)
        val masterPlaylist = runSuspendCatching {
            httpClient.fetchText(
                url = streamUrl,
                headers = fetchHeaders(referer),
                throwOnFailure = true,
            )
        }.getOrElse {
            analyticsTracker.logExtractorFailure(
                "Rutube",
                streamUrl,
                "failed to load master playlist, fallback to auto",
                it,
            )
            return candidates.withAutoQualityLabel(autoQualityLabel)
        }

        var pendingQuality: String? = null
        masterPlaylist.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                    pendingQuality = qualityLabelFromStreamInfo(line)
                    return@forEach
                }

                val quality = pendingQuality
                if (quality != null && !line.startsWith("#")) {
                    val variantUrl = normalizeUrl(line, streamUrl)
                    if (variantUrl.isNotBlank() && !candidates.containsKey(quality)) {
                        candidates[quality] = variantUrl
                    }
                    pendingQuality = null
                }
            }

        return orderQualityMap(candidates)
            .withAutoQualityLabel(autoQualityLabel)
    }

    private fun qualityLabelFromStreamInfo(line: String): String? {
        val height = RESOLUTION_PATTERN.find(line)
            ?.groupValues
            ?.getOrNull(2)
            ?.toIntOrNull()
            ?: return null

        return when (height) {
            144, 240, 360, 480, 720, 1080, 1440, 2160 -> "${height}p"
            else -> null
        }
    }

    private fun extractVideoId(url: String): String? {
        val segments = runCatching {
            Url(url).encodedPath
                .trim('/')
                .split('/')
                .filter { it.isNotBlank() }
        }.getOrDefault(emptyList())

        val pathId = segments
            .firstOrNull { VIDEO_ID_PATTERN.matches(it) }
        if (!pathId.isNullOrBlank()) return pathId

        return VIDEO_ID_PATTERN.find(url)?.groupValues?.getOrNull(1)
    }

    private fun normalizeUrl(
        url: String,
        baseUrl: String = "",
    ): String {
        val trimmed = url.trim().trim('"').trim('\'')
        if (trimmed.isBlank()) return ""

        return when {
            trimmed.hasKnownUrlScheme() -> normalizeUrlScheme(trimmed)
            trimmed.startsWith("/") ->
                resolveRelativeUrl(trimmed, baseUrl) { "$RUTUBE_ORIGIN$trimmed" }

            else -> resolveRelativeUrl(trimmed, baseUrl) { "https://$trimmed" }
        }
    }

    private fun streamHeaders(referer: String): Map<String, String> = mapOf(
        "Referer" to referer,
        "Origin" to RUTUBE_ORIGIN,
        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
    )

    private fun fetchHeaders(referer: String): Map<String, String> = streamHeaders(referer) + ("Accept" to "*/*")

    private companion object {
        const val RUTUBE_ORIGIN = "https://rutube.ru"
        val VIDEO_ID_PATTERN = Regex("(?i)([a-f0-9]{32})")
        val RESOLUTION_PATTERN = Regex("""(?i)RESOLUTION=(\d+)x(\d+)""")
    }
}
