// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.isYummyPlayerUrl
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.core.utils.network.RU_ACCEPT_LANGUAGE
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.PlayerStreamUnavailableCause
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.normalizeUrlScheme
import su.afk.yummy.tv.feature.player.extractor.common.orderQualityMap
import su.afk.yummy.tv.feature.player.extractor.common.withAutoQualityLabel
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

internal class YummyPlayerExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    private val proxy = YummyPlayerLoopbackProxy(
        httpClient = httpClient,
        userAgentProvider = { userAgents.userAgent },
    )

    override fun supports(url: String): Boolean = url.isYummyPlayerUrl()

    override fun releaseSession(): Boolean = proxy.release()

    override suspend fun extract(
        request: PlayerStreamRequest,
    ): PlayerStreamResolveResult = withContext(Dispatchers.IO) {
        extractInternal(request)
    }

    private suspend fun extractInternal(request: PlayerStreamRequest): PlayerStreamResolveResult {
        val normalizedUrl = normalizeUrlScheme(request.iframeUrl.trim())
        val parsedUrl = parsePlayerUrl(normalizedUrl)
            ?: return fail(normalizedUrl, "invalid player URL")

        val playerPageUrl = buildPlayerPageUrl(parsedUrl)
        val pageResponse = runSuspendCatching {
            httpClient.getText(
                url = playerPageUrl,
                headers = mapOf(
                    HttpHeaderNames.USER_AGENT to userAgents.userAgent,
                    "Referer" to YUMMY_SITE_REFERER,
                    "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                    "Accept-Language" to RU_ACCEPT_LANGUAGE,
                ),
            )
        }.getOrElse {
            return fail(normalizedUrl, "failed to load player page", it)
        }

        if (pageResponse.statusCode == HTTP_NOT_FOUND) {
            return PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound)
        }
        if (!pageResponse.isSuccess) {
            return fail(normalizedUrl, "player page HTTP ${pageResponse.statusCode}")
        }

        val token = extractPlayerToken(pageResponse.body)
            ?: return fail(normalizedUrl, "missing yp-token in player page")

        val encodedEpisode = URLEncoder.encode(parsedUrl.episode, Charsets.UTF_8.name())
        val apiUrl = "https://${parsedUrl.host}/api/media/${parsedUrl.animeId}/episodes/$encodedEpisode"
        val apiHeaders = buildMap {
            put(HttpHeaderNames.USER_AGENT, userAgents.userAgent)
            put("Referer", playerPageUrl)
            put("Origin", "https://${parsedUrl.host}")
            put("Accept", "application/json")
            put("X-Player-Token", token)
            pageResponse.setCookieHeader.takeIf { it.isNotBlank() }?.let { put("Cookie", it) }
        }

        val apiResponse = runSuspendCatching {
            httpClient.getText(url = apiUrl, headers = apiHeaders)
        }.getOrElse {
            return fail(normalizedUrl, "failed to load episode metadata", it)
        }

        if (apiResponse.statusCode == HTTP_NOT_FOUND) {
            return PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound)
        }
        if (!apiResponse.isSuccess) {
            return fail(normalizedUrl, "episode metadata HTTP ${apiResponse.statusCode}")
        }

        val metadata = runCatching { parseEpisodeMetadata(JSONObject(apiResponse.body)) }
            .getOrElse { return fail(normalizedUrl, "failed to parse episode metadata", it) }

        if (metadata.bases.isEmpty()) {
            return fail(normalizedUrl, "empty CDN bases list")
        }

        val aesKey = runCatching { YummyPlayerCrypto.deriveAesKey(metadata.keyBase64) }
            .getOrElse { return fail(normalizedUrl, "invalid encryption key", it) }

        val manifestRelPath = extractRelativePath(metadata.manifestUrl, metadata.bases, parsedUrl)
            ?: return fail(normalizedUrl, "manifest URL does not match any CDN base")

        val rawManifestXml = fetchManifestXml(manifestRelPath, metadata.bases)
            ?: return fail(normalizedUrl, "failed to fetch DASH manifest from all CDN bases")

        val requestedAudio = parsedUrl.defaultAudio ?: metadata.defaultAudio
        val targetAlias = resolveAudioAlias(requestedAudio, metadata.tracks)
        val filteredManifestXml = YummyPlayerMpdUtils.filterAudioByAlias(rawManifestXml, targetAlias)

        val episodePrefix = "${parsedUrl.animeId}/${parsedUrl.episode}/"
        val sessionId = UUID.randomUUID().toString().replace("-", "").take(12)
        val session = YummyPlayerLoopbackProxy.Session(
            id = sessionId,
            manifestRelPath = manifestRelPath,
            episodePrefix = episodePrefix,
            manifestXml = filteredManifestXml,
            bases = metadata.bases,
            aesKey = aesKey,
        )

        val port = runCatching { proxy.registerSession(session) }
            .getOrElse { return fail(normalizedUrl, "failed to start loopback proxy", it) }

        val baseManifestUrl = "http://127.0.0.1:$port/s/$sessionId/$manifestRelPath"
        val heights = YummyPlayerMpdUtils.extractVideoHeights(filteredManifestXml)
        val rawQualities = LinkedHashMap<String, String>()
        rawQualities["auto"] = baseManifestUrl
        heights.forEach { height ->
            rawQualities["${height}p"] = "$baseManifestUrl?h=$height"
        }

        val orderedQualities = orderQualityMap(rawQualities)
            .withAutoQualityLabel(request.autoQualityLabel)

        return PlayerStreamResolveResult.Stream(
            url = orderedQualities.values.last(),
            headers = emptyMap(),
            qualities = orderedQualities.takeIf { it.size > 1 },
        )
    }

    private suspend fun fetchManifestXml(manifestRelPath: String, bases: List<String>): String? {
        val fetchPath = if (YummyPlayerCrypto.shouldRewriteToBmp(manifestRelPath)) {
            YummyPlayerCrypto.toBmpPath(manifestRelPath)
        } else {
            manifestRelPath
        }
        val headers = mapOf(HttpHeaderNames.USER_AGENT to userAgents.userAgent)
        for (base in bases) {
            val url = "${base.trimEnd('/')}/$fetchPath"
            val response = runSuspendCatching {
                httpClient.getBytes(url = url, headers = headers)
            }.getOrNull() ?: continue
            if (!response.isSuccess || response.bodyBytes.isEmpty()) continue

            val stripped = YummyPlayerCrypto.stripBmpHeader(response.bodyBytes)
            val xml = stripped.toString(Charsets.UTF_8)
            if (xml.contains("<MPD", ignoreCase = true)) {
                return xml
            }
        }
        return null
    }

    private fun fail(
        url: String,
        step: String,
        throwable: Throwable? = null,
    ): PlayerStreamResolveResult.Failed {
        analyticsTracker.logExtractorFailure(SOURCE_NAME, url, step, throwable)
        return PlayerStreamResolveResult.Failed("$SOURCE_NAME: $step")
    }

    internal data class ParsedPlayerUrl(
        val host: String,
        val animeId: String,
        val episode: String,
        val defaultAudio: String?,
    )

    internal data class TrackInfo(
        val id: String,
        val type: String,
        val studio: String?,
    )

    internal data class EpisodeMetadata(
        val manifestUrl: String,
        val bases: List<String>,
        val keyBase64: String,
        val defaultAudio: String?,
        val tracks: List<TrackInfo>,
    )

    internal companion object {
        private const val SOURCE_NAME = "YummyPlayer"
        private const val YUMMY_SITE_REFERER = "https://ru.yummyani.me/"
        private const val YUMMY_SITE_ORIGIN_ENCODED = "https%3A%2F%2Fru.yummyani.me"
        private const val HTTP_NOT_FOUND = 404

        private val PLAYER_URL_REGEX = Regex(
            """^https?://((?:test\.)?yummyplayer\.me)/player/([1-9]\d*)/(\d+(?:\.\d+)?)(?:\?([^#]*))?""",
            RegexOption.IGNORE_CASE,
        )

        private val META_TOKEN_PATTERNS = listOf(
            Regex("""<meta\s+[^>]*name=["']yp-token["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta\s+[^>]*content=["']([^"']+)["'][^>]*name=["']yp-token["']""", RegexOption.IGNORE_CASE),
        )

        internal fun parsePlayerUrl(url: String): ParsedPlayerUrl? {
            val match = PLAYER_URL_REGEX.find(url) ?: return null
            val host = match.groupValues[1].lowercase()
            val animeId = match.groupValues[2]
            val episode = match.groupValues[3]
            val query = match.groupValues.getOrNull(4).orEmpty()
            val defaultAudio = query.split('&')
                .mapNotNull { part ->
                    val eq = part.indexOf('=')
                    if (eq > 0 && part.substring(0, eq) == "default_audio") {
                        runCatching {
                            URLDecoder.decode(part.substring(eq + 1), Charsets.UTF_8.name())
                        }.getOrNull()?.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }
                }
                .firstOrNull()
            return ParsedPlayerUrl(
                host = host,
                animeId = animeId,
                episode = episode,
                defaultAudio = defaultAudio,
            )
        }

        internal fun buildPlayerPageUrl(parsed: ParsedPlayerUrl): String = buildString {
            append("https://${parsed.host}/player/${parsed.animeId}/${parsed.episode}?")
            if (!parsed.defaultAudio.isNullOrBlank()) {
                append("default_audio=${parsed.defaultAudio}&")
            }
            append("parent_origin=$YUMMY_SITE_ORIGIN_ENCODED")
        }

        internal fun extractPlayerToken(html: String): String? {
            for (pattern in META_TOKEN_PATTERNS) {
                val value = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
                if (!value.isNullOrEmpty() && !value.startsWith("<!--#")) {
                    return value
                }
            }
            return null
        }

        internal fun parseEpisodeMetadata(json: JSONObject): EpisodeMetadata {
            val manifestUrl = json.optString("url").trim()
            require(manifestUrl.isNotEmpty()) { "Missing url field" }
            val keyBase64 = json.optString("k").trim()
            require(keyBase64.isNotEmpty()) { "Missing k field" }

            val basesArray = json.optJSONArray("bases") ?: JSONArray()
            val bases = buildList {
                for (i in 0 until basesArray.length()) {
                    val base = basesArray.optString(i).trim()
                    if (base.isNotEmpty()) add(base)
                }
            }

            val defaultAudio = json.optString("default_audio")
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

            val tracksArray = json.optJSONArray("tracks") ?: JSONArray()
            val tracks = buildList {
                for (i in 0 until tracksArray.length()) {
                    val item = tracksArray.optJSONObject(i) ?: continue
                    val id = item.optString("id").trim()
                    if (id.isEmpty()) continue
                    val type = item.optString("type").trim()
                    val studio = if (item.isNull("studio")) null else item.opt("studio")?.toString()?.trim()
                    add(TrackInfo(id = id, type = type, studio = studio?.takeIf { it.isNotEmpty() }))
                }
            }

            return EpisodeMetadata(
                manifestUrl = manifestUrl,
                bases = bases,
                keyBase64 = keyBase64,
                defaultAudio = defaultAudio,
                tracks = tracks,
            )
        }

        internal fun extractRelativePath(
            manifestUrl: String,
            bases: List<String>,
            parsedUrl: ParsedPlayerUrl? = null,
        ): String? {
            for (base in bases) {
                val prefix = base.trimEnd('/') + "/"
                if (manifestUrl.startsWith(prefix, ignoreCase = true)) {
                    return manifestUrl.substring(prefix.length).trimStart('/')
                }
            }
            // Если хост manifestUrl не совпал со списком bases (ротация CDN),
            // ищем относительный путь по известному префиксу `{animeId}/{episode}/`.
            if (parsedUrl != null) {
                val marker = "/${parsedUrl.animeId}/${parsedUrl.episode}/"
                val idx = manifestUrl.indexOf(marker)
                if (idx >= 0) {
                    return manifestUrl.substring(idx + 1)
                }
            }
            return null
        }

        internal fun resolveAudioAlias(requestedAudio: String?, tracks: List<TrackInfo>): String? {
            val requested = requestedAudio?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (requested.equals("original", ignoreCase = true)) return "original"
            tracks.firstOrNull { it.studio == requested }?.let { return it.id }
            tracks.firstOrNull { it.id.equals(requested, ignoreCase = true) }?.let { return it.id }
            return null
        }
    }
}
