// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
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
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpResponse
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal class YummyPlayerExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val userAgents: BrowserUserAgentProvider,
) : PlayerStreamExtractor {

    private val proxy: YummyPlayerProxyServer = createYummyPlayerProxy(
        httpClient = httpClient,
        userAgentProvider = { userAgents.userAgent },
    )

    override fun supports(url: String): Boolean = url.isYummyPlayerUrl()

    override fun releaseSession(): Boolean = proxy.release()

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult =
        withContext(Dispatchers.IO) {
            extractInternal(request)
        }

    @OptIn(ExperimentalUuidApi::class)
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

        val metadata = when (
            val metaResult = fetchEpisodeMetadata(normalizedUrl, parsedUrl, playerPageUrl, pageResponse)
        ) {
            is MetadataLoadResult.Success -> metaResult.metadata
            is MetadataLoadResult.Failure -> return metaResult.result
        }

        val aesKey = runCatching { YummyPlayerCrypto.deriveAesKey(metadata.keyBase64) }
            .getOrElse { return fail(normalizedUrl, "invalid encryption key", it) }

        val manifestRelPath = extractRelativePath(metadata.manifestUrl, metadata.bases, parsedUrl)
            ?: return fail(normalizedUrl, "manifest URL does not match any CDN base")

        val rawManifestXml = when (val manifestResult = fetchManifestXml(manifestRelPath, metadata.bases)) {
            is ManifestFetchResult.Success -> manifestResult.xml
            ManifestFetchResult.NotFound ->
                return PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound)
            is ManifestFetchResult.Failed ->
                return fail(
                    normalizedUrl,
                    "failed to fetch DASH manifest from all CDN bases (${manifestResult.summary})",
                )
        }

        return registerProxyAndBuildStream(
            normalizedUrl = normalizedUrl,
            parsedUrl = parsedUrl,
            metadata = metadata,
            manifestData = Triple(manifestRelPath, rawManifestXml, aesKey),
            autoQualityLabel = request.autoQualityLabel,
        )
    }

    private sealed interface MetadataLoadResult {
        data class Success(val metadata: EpisodeMetadata) : MetadataLoadResult
        data class Failure(val result: PlayerStreamResolveResult) : MetadataLoadResult
    }

    private suspend fun fetchEpisodeMetadata(
        normalizedUrl: String,
        parsedUrl: ParsedPlayerUrl,
        playerPageUrl: String,
        pageResponse: PlayerHttpResponse,
    ): MetadataLoadResult {
        val token = extractPlayerToken(pageResponse.body)
            ?: return MetadataLoadResult.Failure(fail(normalizedUrl, "missing yp-token in player page"))

        val encodedEpisode = parsedUrl.episode.encodeURLParameter()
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
            return MetadataLoadResult.Failure(fail(normalizedUrl, "failed to load episode metadata", it))
        }

        if (apiResponse.statusCode == HTTP_NOT_FOUND) {
            return MetadataLoadResult.Failure(
                PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound),
            )
        }
        if (!apiResponse.isSuccess) {
            return MetadataLoadResult.Failure(fail(normalizedUrl, "episode metadata HTTP ${apiResponse.statusCode}"))
        }

        val metadata = runCatching { parseEpisodeMetadata(apiResponse.body) }
            .getOrElse {
                return MetadataLoadResult.Failure(fail(normalizedUrl, "failed to parse episode metadata", it))
            }
        if (metadata.bases.isEmpty()) {
            return MetadataLoadResult.Failure(fail(normalizedUrl, "empty CDN bases list"))
        }
        return MetadataLoadResult.Success(metadata)
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun registerProxyAndBuildStream(
        normalizedUrl: String,
        parsedUrl: ParsedPlayerUrl,
        metadata: EpisodeMetadata,
        manifestData: Triple<String, String, ByteArray>,
        autoQualityLabel: String,
    ): PlayerStreamResolveResult {
        val (manifestRelPath, rawManifestXml, aesKey) = manifestData
        val requestedAudio = parsedUrl.defaultAudio ?: metadata.defaultAudio
        val targetAlias = resolveAudioAlias(requestedAudio, metadata.tracks)
        val filteredManifestXml = YummyPlayerMpdUtils.filterAudioByAlias(rawManifestXml, targetAlias)

        val episodePrefix = "${parsedUrl.animeId}/${parsedUrl.episode}/"
        val sessionId = Uuid.random().toString().replace("-", "").take(12)
        val session = YummyPlayerProxySession(
            id = sessionId,
            manifestRelPath = manifestRelPath,
            episodePrefix = episodePrefix,
            manifestXml = filteredManifestXml,
            bases = metadata.bases,
            aesKey = aesKey,
        )

        val port = runCatching { proxy.registerSession(session) }
            .getOrElse { return fail(normalizedUrl, "failed to start loopback proxy", it) }

        val heights = YummyPlayerMpdUtils.extractVideoHeights(filteredManifestXml)
        val rawQualities = LinkedHashMap<String, String>()
        rawQualities["auto"] = proxy.manifestUrl(port, session, targetHeight = null)
        heights.forEach { height ->
            rawQualities["${height}p"] = proxy.manifestUrl(port, session, targetHeight = height)
        }

        val orderedQualities = orderQualityMap(rawQualities)
            .withAutoQualityLabel(autoQualityLabel)

        return PlayerStreamResolveResult.Stream(
            url = orderedQualities.values.last(),
            headers = emptyMap(),
            qualities = orderedQualities.takeIf { it.size > 1 },
        )
    }

    private suspend fun fetchManifestXml(
        manifestRelPath: String,
        bases: List<String>,
    ): ManifestFetchResult {
        val fetchPath = if (YummyPlayerCrypto.shouldRewriteToBmp(manifestRelPath)) {
            YummyPlayerCrypto.toBmpPath(manifestRelPath)
        } else {
            manifestRelPath
        }
        val headers = mapOf(HttpHeaderNames.USER_AGENT to userAgents.userAgent)
        var lastReasons: Set<String> = emptySet()
        for (pass in 0 until MANIFEST_FETCH_MAX_PASSES) {
            if (pass > 0) delay(MANIFEST_RETRY_DELAY_MS)
            val passOutcome = runManifestFetchPass(bases, fetchPath, headers)
            when (passOutcome) {
                is ManifestPassOutcome.Final -> return passOutcome.result
                is ManifestPassOutcome.RetryableFailure -> lastReasons = passOutcome.reasons
            }
        }
        return ManifestFetchResult.Failed(lastReasons.joinToString(", ").ifEmpty { "unknown" })
    }

    private suspend fun runManifestFetchPass(
        bases: List<String>,
        fetchPath: String,
        headers: Map<String, String>,
    ): ManifestPassOutcome {
        var allNotFound = bases.isNotEmpty()
        var hasTransientFailure = false
        val reasons = LinkedHashSet<String>()
        for (base in bases) {
            when (val probe = fetchManifestFromBase("${base.trimEnd('/')}/$fetchPath", headers)) {
                is ManifestBaseProbe.Success -> return ManifestPassOutcome.Final(ManifestFetchResult.Success(probe.xml))
                is ManifestBaseProbe.Failure -> {
                    if (!probe.isNotFound) allNotFound = false
                    if (probe.isTransient) hasTransientFailure = true
                    reasons += probe.reason
                }
            }
        }
        val terminal = when {
            allNotFound -> ManifestFetchResult.NotFound
            !hasTransientFailure -> ManifestFetchResult.Failed(reasons.joinToString(", ").ifEmpty { "unknown" })
            else -> null
        }
        return if (terminal != null) {
            ManifestPassOutcome.Final(terminal)
        } else {
            ManifestPassOutcome.RetryableFailure(reasons)
        }
    }

    private suspend fun fetchManifestFromBase(
        url: String,
        headers: Map<String, String>,
    ): ManifestBaseProbe {
        val response = runSuspendCatching {
            httpClient.getBytes(url = url, headers = headers)
        }.getOrElse { error ->
            return ManifestBaseProbe.Failure(
                reason = error.shortFailureReason(),
                isNotFound = false,
                isTransient = true,
            )
        }
        if (!response.isSuccess) {
            return ManifestBaseProbe.Failure(
                reason = "HTTP ${response.statusCode}",
                isNotFound = response.statusCode == HTTP_NOT_FOUND,
                isTransient = response.statusCode >= HTTP_SERVER_ERROR_START,
            )
        }
        if (response.bodyBytes.isEmpty()) {
            return ManifestBaseProbe.Failure(reason = "empty body", isNotFound = false, isTransient = true)
        }
        val xml = YummyPlayerCrypto.stripBmpHeader(response.bodyBytes).decodeToString()
        return if (xml.contains("<MPD", ignoreCase = true)) {
            ManifestBaseProbe.Success(xml)
        } else {
            ManifestBaseProbe.Failure(reason = "invalid MPD", isNotFound = false, isTransient = false)
        }
    }

    private sealed interface ManifestPassOutcome {
        data class Final(val result: ManifestFetchResult) : ManifestPassOutcome
        data class RetryableFailure(val reasons: Set<String>) : ManifestPassOutcome
    }

    private sealed interface ManifestBaseProbe {
        data class Success(val xml: String) : ManifestBaseProbe
        data class Failure(
            val reason: String,
            val isNotFound: Boolean,
            val isTransient: Boolean,
        ) : ManifestBaseProbe
    }

    private sealed interface ManifestFetchResult {
        data class Success(val xml: String) : ManifestFetchResult
        data object NotFound : ManifestFetchResult
        data class Failed(val summary: String) : ManifestFetchResult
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
        private const val HTTP_SERVER_ERROR_START = 500
        private const val MANIFEST_FETCH_MAX_PASSES = 2
        private const val MANIFEST_RETRY_DELAY_MS = 700L

        private fun Throwable.shortFailureReason(): String {
            val name = this::class.simpleName ?: "IOException"
            val detail = message?.trim()?.take(40).orEmpty()
            return if (detail.isNotEmpty() && !detail.startsWith(name)) "$name: $detail" else name
        }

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
                            part.substring(eq + 1).decodeURLQueryComponent(plusIsSpace = true)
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

        internal fun parseEpisodeMetadata(rawJson: String): EpisodeMetadata {
            val json = Json.parseToJsonElement(rawJson) as? JsonObject
                ?: throw IllegalArgumentException("Expected JSON object")
            return parseEpisodeMetadata(json)
        }

        internal fun parseEpisodeMetadata(json: JsonObject): EpisodeMetadata {
            val manifestUrl = (json["url"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            require(manifestUrl.isNotEmpty()) { "Missing url field" }
            val keyBase64 = (json["k"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            require(keyBase64.isNotEmpty()) { "Missing k field" }

            val basesArray = json["bases"] as? JsonArray ?: JsonArray(emptyList())
            val bases = buildList {
                for (element in basesArray) {
                    val base = (element as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                    if (base.isNotEmpty()) add(base)
                }
            }

            val defaultAudio = (json["default_audio"] as? JsonPrimitive)?.contentOrNull
                ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

            val tracksArray = json["tracks"] as? JsonArray ?: JsonArray(emptyList())
            val tracks = tracksArray.mapNotNull { element ->
                val item = element as? JsonObject ?: return@mapNotNull null
                val id = (item["id"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                if (id.isEmpty()) return@mapNotNull null
                val type = (item["type"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                val studio = (item["studio"] as? JsonPrimitive)?.contentOrNull
                    ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    ?.trim()
                TrackInfo(id = id, type = type, studio = studio)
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
            if (parsedUrl != null) {
                val marker = "/${parsedUrl.animeId}/${parsedUrl.episode}/"
                val idx = manifestUrl.indexOf(marker)
                if (idx >= 0) {
                    return manifestUrl.substring(idx + 1)
                }
            }
            return null
        }

        internal fun resolveAudioAlias(
            requestedAudio: String?,
            tracks: List<TrackInfo>,
        ): String? {
            val requested = requestedAudio?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (requested.equals("original", ignoreCase = true)) return "original"
            tracks.firstOrNull { it.studio == requested }?.let { return it.id }
            tracks.firstOrNull { it.id.equals(requested, ignoreCase = true) }?.let { return it.id }
            return null
        }
    }
}
