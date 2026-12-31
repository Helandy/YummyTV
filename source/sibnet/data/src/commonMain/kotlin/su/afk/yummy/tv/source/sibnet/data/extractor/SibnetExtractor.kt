// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.sibnet.data.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.player.isSibnetPlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.PlayerStreamUnavailableCause
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.hasKnownUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.normalizeUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.resolveRelativeUrl
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

internal class SibnetExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    override fun supports(url: String): Boolean = url.isSibnetPlayerUrl()

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult =
        withContext(Dispatchers.IO) {
            val playerUrl = normalizeUrl(request.iframeUrl)
            try {
                val page = fetchPlayerPage(playerUrl)
                val streamUrl = extractStreamUrl(page, playerUrl) ?: run {
                    analyticsTracker.logExtractorFailure(
                        "Sibnet",
                        playerUrl,
                        "MP4 source was not found",
                    )
                    return@withContext PlayerStreamResolveResult.Failed("MP4 source was not found")
                }

                PlayerStreamResolveResult.Stream(
                    url = streamUrl,
                    headers = mapOf(
                        "Referer" to playerUrl,
                        "Origin" to SIBNET_ORIGIN,
                        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                    ),
                )
            } catch (_: SibnetAccessForbiddenException) {
                analyticsTracker.logExtractorFailure("Sibnet", playerUrl, "HTTP 403: access is forbidden")
                PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.AccessForbidden)
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                analyticsTracker.logExtractorFailure(
                    "Sibnet",
                    playerUrl,
                    "unexpected extractor error",
                    e,
                )
                PlayerStreamResolveResult.Failed(
                    "${e::class.simpleName ?: "Exception"}: ${e.message.orEmpty().take(40)}",
                )
            }
        }

    private suspend fun fetchPlayerPage(playerUrl: String): String {
        val response = httpClient.getText(
            url = playerUrl,
            headers = mapOf(
                "Referer" to YANI_ORIGIN,
                HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            ),
        )
        if (response.statusCode == HTTP_FORBIDDEN) throw SibnetAccessForbiddenException()
        if (!response.isSuccess) {
            throw IllegalStateException("HTTP ${response.statusCode}")
        }
        return response.body
    }

    private fun extractStreamUrl(
        page: String,
        playerUrl: String,
    ): String? = STREAM_URL_PATTERNS
        .firstNotNullOfOrNull { pattern ->
            pattern.find(page)
                ?.groupValues
                ?.getOrNull(1)
                ?.let { normalizeUrl(it, playerUrl) }
        }
        ?.takeIf { it.isNotBlank() }

    private fun normalizeUrl(
        url: String,
        baseUrl: String = "",
    ): String {
        val normalized = url.trim().trim('"', '\'').replace("\\/", "/")
        if (normalized.isBlank()) return ""

        return when {
            normalized.hasKnownUrlScheme() -> normalizeUrlScheme(normalized)
            baseUrl.isNotBlank() -> resolveRelativeUrl(normalized, baseUrl) {
                throw IllegalArgumentException("Invalid baseUrl: $baseUrl")
            }
            else -> "https://$normalized"
        }
    }

    private class SibnetAccessForbiddenException : Exception()

    private companion object {
        const val HTTP_FORBIDDEN = 403
        const val SIBNET_ORIGIN = "https://video.sibnet.ru"
        const val YANI_ORIGIN = "https://yani.tv/"

        val STREAM_URL_PATTERNS = listOf(
            Regex("""player\.src\(\s*\[\s*\{\s*src\s*:\s*["']([^"']+)"""),
            Regex("""<source[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        )
    }
}
