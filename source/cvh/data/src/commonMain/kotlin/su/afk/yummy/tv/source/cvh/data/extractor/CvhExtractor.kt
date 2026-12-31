// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.cvh.data.extractor

import io.ktor.http.decodeURLQueryComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.common.player.OkCdnHostFailover
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.cdnHostOrNull
import su.afk.yummy.tv.core.common.player.isCvhPlayerUrl
import su.afk.yummy.tv.core.common.player.isIpv4Host
import su.afk.yummy.tv.core.common.player.withCdnHost
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.PlayerStreamUnavailableCause
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.fetchJsonObject
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.optBoolean
import su.afk.yummy.tv.feature.player.extractor.common.optInt
import su.afk.yummy.tv.feature.player.extractor.common.optIntOrNull
import su.afk.yummy.tv.feature.player.extractor.common.optJsonArray
import su.afk.yummy.tv.feature.player.extractor.common.optJsonObject
import su.afk.yummy.tv.feature.player.extractor.common.optString
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.network.streamHeaders

// CVH (CdnVideoHub) iframe URL format:
//   //ru.yummyani.me/iframeCVH.html?dubbing_code=AnilibriaTV&anime_id=31240&episode=1
//
// Flow: playlist API → find vkId by episode+voice → video API → hlsUrl
//
// See `docs/cvh-player.md`: signed-link anatomy, measured node failures and why HLS is skipped.
internal class CvhExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    override val reportsOwnProgress: Boolean = true

    override fun supports(url: String): Boolean = url.isCvhPlayerUrl()

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult = extractQualities(
        iframeUrl = request.iframeUrl,
        useFailoverHost = request.forceRefresh,
        onStatus = request.onStatus,
    )

    /**
     * @param useFailoverHost перерезолв после сбоя воспроизведения: основной узел okcdn мог
     *   обрывать ответы, поэтому все качества переводятся на failoverHost из ответа API — он
     *   отдаёт тот же файл по той же подписанной ссылке.
     */
    private suspend fun extractQualities(
        iframeUrl: String,
        useFailoverHost: Boolean,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): PlayerStreamResolveResult = withContext(Dispatchers.IO) {
        try {
            val fullUrl = if (iframeUrl.startsWith("//")) "https:$iframeUrl" else iframeUrl
            val query = fullUrl.substringAfter("?", "")
            val params = parseQuery(query)

            val animeId = params["anime_id"] ?: run {
                logFailure(iframeUrl, "missing anime_id")
                return@withContext PlayerStreamResolveResult.Failed("missing anime_id")
            }
            val vkIdResult = resolvePlaylistVkId(iframeUrl, animeId, params, onStatus)
            val resolved = when (vkIdResult) {
                is VkIdResolution.Found -> vkIdResult
                is VkIdResolution.Failure -> return@withContext vkIdResult.result
            }
            val vkId = resolved.vkId
            val episodeNum = resolved.episodeNum
            val dubbingCode = resolved.dubbingCode

            onStatus(PlayerStreamResolveStatus.RequestingStream)
            val videoJson = fetchJsonWithRetry(url = "$VIDEO_URL/$vkId", onStatus = onStatus)
            onStatus(PlayerStreamResolveStatus.DecodingLinks)
            val failoverHost = videoJson.optString("failoverHost").takeIf { it.isNotBlank() }
            val sources = videoJson.optJsonObject("sources") ?: run {
                logFailure(iframeUrl, "video response has no sources")
                return@withContext PlayerStreamResolveResult.Failed("video response has no sources")
            }

            // No Auto/HLS entry: CdnVideoHub's HLS manifests embed raw CDN-IP segment
            // URLs that aren't rewritten to failoverHost, which breaks HLS downloads.
            // MP4 qualities only; keys.last() = best available (used as default quality).
            val qualities = buildMp4Qualities(sources, failoverHost, useFailoverHost)

            if (qualities.isEmpty()) {
                logFailure(iframeUrl, "no mp4 qualities in sources")
                return@withContext PlayerStreamResolveResult.Failed("no mp4 qualities in sources")
            }
            analyticsTracker.log(PersistedLogTags.CVH_EXTRACTOR) {
                "Resolved vkId=$vkId episode=$episodeNum dubbing=$dubbingCode " +
                    "qualities=${qualities.keys} failoverHost=$failoverHost " +
                    "useFailoverHost=$useFailoverHost hosts=${qualities.values.map(::hostOf).distinct()}"
            }
            failoverHost?.let { failover ->
                qualities.values.mapNotNull(::hostOf).distinct()
                    .forEach { primary -> OkCdnHostFailover.register(primary, failover) }
            }
            PlayerStreamResolveResult.Stream(
                url = qualities.values.last(),
                headers = userAgents.streamHeaders(),
                qualities = qualities,
                // Пусто, когда ссылки уже выданы на этом узле: переезжать некуда.
                failoverHost = failoverHost?.takeIf { it != hostOf(qualities.values.last()) },
            )
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            analyticsTracker.logExtractorFailure("CVH", iframeUrl, "unexpected extractor error", e)
            PlayerStreamResolveResult.Failed("${e::class.simpleName ?: "Exception"}: ${e.message.orEmpty().take(60)}")
        }
    }

    private sealed interface VkIdResolution {
        data class Found(
            val vkId: String,
            val episodeNum: Int,
            val dubbingCode: String,
        ) : VkIdResolution

        data class Failure(val result: PlayerStreamResolveResult) : VkIdResolution
    }

    private suspend fun resolvePlaylistVkId(
        iframeUrl: String,
        animeId: String,
        params: Map<String, String>,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): VkIdResolution {
        val episodeNum = (params["episode"] ?: "1").toIntOrNull() ?: 1
        val dubbingCode = params["dubbing_code"] ?: ""
        val dubbingLabel = params["dubbing"] ?: ""

        onStatus(PlayerStreamResolveStatus.FetchingPage)
        val playlistJson = fetchJsonWithRetry(
            url = "$PLAYLIST_URL?pub=$PUBLISHER_ID&id=$animeId&aggr=$AGGREGATOR",
            onStatus = onStatus,
        )
        onStatus(PlayerStreamResolveStatus.ParsingPage)
        val tags = playlistJson.optJsonArray("tags")
            ?.let { array -> (0 until array.size).map { array.optInt(it) } }
            .orEmpty()
        val items = playlistJson.optJsonArray("items")
        if (isCvhRegionBlocked(tags, hasItems = (items?.size ?: 0) > 0)) {
            logFailure(iframeUrl, "playlist is blocked in Russia (tags=$tags)")
            return VkIdResolution.Failure(
                PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.RegionBlocked),
            )
        }
        if (items == null) {
            logFailure(iframeUrl, "playlist has no items")
            return VkIdResolution.Failure(PlayerStreamResolveResult.Unavailable())
        }
        // Default true keeps the pre-existing episode filtering if the field ever disappears.
        val isSerial = playlistJson.optBoolean("isSerial", true)
        val playlistItems = (0 until items.size).mapNotNull { index ->
            val item = items.optJsonObject(index) ?: return@mapNotNull null
            CvhPlaylistItem(
                vkId = item.optString("vkId"),
                voiceStudio = item.optString("voiceStudio"),
                voiceType = item.optString("voiceType"),
                episode = item.optIntOrNull("episode"),
            )
        }
        onStatus(PlayerStreamResolveStatus.SelectingDubbing)
        val item = selectCvhItem(
            items = playlistItems,
            isSerial = isSerial,
            episodeNum = episodeNum,
            dubbingCode = dubbingCode,
            dubbingLabel = dubbingLabel,
        )
        val vkId = item?.vkId?.takeIf { it.isNotEmpty() }
        return when {
            item == null -> {
                logFailure(
                    iframeUrl,
                    "no playlist item for episode $episodeNum (isSerial=$isSerial, items=${playlistItems.size})",
                )
                VkIdResolution.Failure(PlayerStreamResolveResult.Unavailable())
            }
            vkId == null -> {
                logFailure(iframeUrl, "playlist item has no vkId")
                VkIdResolution.Failure(PlayerStreamResolveResult.Failed("playlist item has no vkId"))
            }
            else -> VkIdResolution.Found(vkId = vkId, episodeNum = episodeNum, dubbingCode = dubbingCode)
        }
    }

    private fun buildMp4Qualities(
        sources: JsonObject,
        failoverHost: String?,
        useFailoverHost: Boolean,
    ): LinkedHashMap<String, String> = LinkedHashMap<String, String>().apply {
        putCvhQuality("240p", sources.optString("mpegLowestUrl"), failoverHost, useFailoverHost)
        putCvhQuality("360p", sources.optString("mpegLowUrl"), failoverHost, useFailoverHost)
        putCvhQuality("480p", sources.optString("mpegMediumUrl"), failoverHost, useFailoverHost)
        putCvhQuality("720p", sources.optString("mpegHighUrl"), failoverHost, useFailoverHost)
        putCvhQuality("1080p", sources.optString("mpegFullHdUrl"), failoverHost, useFailoverHost)
        // 1440p приходит под двумя ключами (mpegQhdUrl / mpeg2kUrl): берём один, чтобы не дублировать качество.
        val qhdUrl = sources.optString("mpegQhdUrl").ifBlank { sources.optString("mpeg2kUrl") }
        putCvhQuality("1440p", qhdUrl, failoverHost, useFailoverHost)
        // Ярлык строго «NNNp»: «4K» qualityHeight() распарсит как высоту 4.
        putCvhQuality("2160p", sources.optString("mpeg4kUrl"), failoverHost, useFailoverHost)
    }

    /**
     * HTTP-ошибка бросает исключение (а не маскируется под JSONException на HTML-теле), один
     * повтор после короткой паузы закрывает кратковременные сбои сети на слабых приставках.
     */
    private suspend fun fetchJsonWithRetry(
        url: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): JsonObject {
        val headers = jsonHeaders(REFERER)
        return try {
            httpClient.fetchJsonObject(url = url, headers = headers, throwOnFailure = true)
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            onStatus(PlayerStreamResolveStatus.Retrying)
            delay(RETRY_DELAY_MS)
            httpClient.fetchJsonObject(url = url, headers = headers, throwOnFailure = true)
        }
    }

    private fun logFailure(
        iframeUrl: String,
        reason: String,
    ) {
        analyticsTracker.logExtractorFailure("CVH", iframeUrl, reason)
    }

    private fun parseQuery(query: String): Map<String, String> = query.split("&").mapNotNull { pair ->
        val eq = pair.indexOf('=')
        if (eq < 0) {
            null
        } else {
            pair.substring(0, eq) to pair.substring(eq + 1).decodeURLQueryComponent(plusIsSpace = true)
        }
    }.toMap()

    private fun jsonHeaders(referer: String): Map<String, String> = mapOf(
        "Origin" to ORIGIN,
        "Referer" to referer,
        HttpHeaderNames.USER_AGENT to userAgents.userAgent,
        "Accept" to "application/json",
    )

    private fun LinkedHashMap<String, String>.putCvhQuality(
        label: String,
        url: String,
        failoverHost: String?,
        useFailoverHost: Boolean,
    ) {
        val sourceUrl = url.takeIf { it.isNotBlank() } ?: return
        this[label] = normalizeOkCdnHost(sourceUrl, failoverHost, useFailoverHost)
    }

    /**
     * Сырые IP-адреса CDN всегда меняются на failoverHost; именованный узел — только когда
     * [forceFailover] (перерезолв после сбоя).
     */
    private fun normalizeOkCdnHost(
        url: String,
        failoverHost: String?,
        forceFailover: Boolean,
    ): String {
        val host = failoverHost?.takeIf { it.isNotBlank() } ?: return url
        val currentHost = url.cdnHostOrNull() ?: return url
        if (!forceFailover && !currentHost.isIpv4Host()) return url

        return url.withCdnHost(host)
    }

    private fun hostOf(url: String): String? = url.cdnHostOrNull()

    private companion object {
        const val PLAYLIST_URL = "https://plapi.cdnvideohub.com/api/v1/player/sv/playlist"
        const val VIDEO_URL = "https://plapi.cdnvideohub.com/api/v1/player/sv/video"
        const val PUBLISHER_ID = "745"
        const val AGGREGATOR = "mali"
        const val REFERER = "https://ru.yummyani.me/"
        const val ORIGIN = "https://ru.yummyani.me"
        const val RETRY_DELAY_MS = 700L
    }
}
