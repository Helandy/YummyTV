// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
// Синхронный iOS callback-мост.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.source.alloha.data.extractor

import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import platform.Foundation.NSLock
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.isAllohaPlayerUrl
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import su.afk.yummy.tv.feature.player.extractor.common.optInt
import su.afk.yummy.tv.feature.player.extractor.common.optJsonArray
import su.afk.yummy.tv.feature.player.extractor.common.optJsonObject
import su.afk.yummy.tv.feature.player.extractor.common.optLongOrNull
import su.afk.yummy.tv.feature.player.extractor.common.optString
import su.afk.yummy.tv.feature.player.extractor.common.optStringOrNull
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

/**
 * KMP/iOS-реализация экстрактора Alloha поверх Ktor [PlayerHttpClient].
 * Открывает HLS-сессию через страницу плеера + подпись `Borth` + `POST /bnsi/movies/<id>`,
 * извлекает `Authorizations` из `app.js` и отдаёт HLS-потоки для `AVPlayer`.
 */
internal class IosAllohaExtractor(
    private val httpClient: PlayerHttpClient,
    private val analyticsTracker: AnalyticsTracker,
    private val environment: AllohaPlatformEnvironment,
) : PlayerStreamExtractor {

    private val apiKeyCacheMutex = Mutex()
    private val apiKeyCache = mutableMapOf<String, String>()
    private val sessionLock = NSLock()
    private var activeSocket: IosAllohaPlaybackSocket? = null
    private var activeReporter: IosAllohaViewReporter? = null

    override val reportsOwnProgress: Boolean = true

    override fun supports(url: String): Boolean = url.isAllohaPlayerUrl()

    override fun releaseSession(): Boolean {
        sessionLock.lock()
        val socket: IosAllohaPlaybackSocket?
        val reporter: IosAllohaViewReporter?
        try {
            socket = activeSocket
            reporter = activeReporter
            activeSocket = null
            activeReporter = null
        } finally {
            sessionLock.unlock()
        }
        if (socket == null && reporter == null) {
            AllohaEdgeHash.resetDiagnostics()
            return false
        }
        socket?.close()
        reporter?.close()
        AllohaEdgeHash.resetDiagnostics()
        return true
    }

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult {
        val iframeUrl = request.iframeUrl
        request.onStatus(PlayerStreamResolveStatus.OpeningSession)
        val opened = try {
            withContext(Dispatchers.IO) { openWithRetry(iframeUrl, request.onStatus) }
        } catch (error: AllohaSourceUnavailableException) {
            analyticsTracker.logExtractorFailure("Alloha", iframeUrl, error.message ?: "no source")
            return PlayerStreamResolveResult.Unavailable(message = null)
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            analyticsTracker.logExtractorFailure("Alloha", iframeUrl, error.message ?: "invalid response", error)
            return PlayerStreamResolveResult.Failed(
                "Alloha: session was not opened (${error.message.orEmpty().take(MAX_REASON_LENGTH)})",
            )
        }
        request.onStatus(PlayerStreamResolveStatus.RequestingStream)
        val identified = opened.copy(
            headers = opened.headers + (AllohaEdgeHash.REQUEST_MARKER to "1"),
        )
        return buildAllohaStream(
            opened = withSocket(
                opened = identified,
                iframeUrl = iframeUrl,
                preferredQualityLabel = request.autoQualityLabel,
                positionMs = request.positionMs,
                durationMs = request.durationMs,
            ),
            preferredQualityLabel = request.autoQualityLabel,
        )
    }

    private suspend fun withSocket(
        opened: AllohaOpenedSession,
        iframeUrl: String,
        preferredQualityLabel: String?,
        positionMs: () -> Long,
        durationMs: () -> Long,
    ): AllohaOpenedSession {
        releaseSession()
        val profile = environment.clientProfile
        AllohaEdgeHash.authKeyPresent = opened.authKeyPresent
        AllohaEdgeHash.mirrorPicked = opened.mirrorPicked
        AllohaEdgeHash.fingerprintFallback = profile.fingerprint
        val ticket = opened.socketTicket
        if (ticket == null) {
            val fallback = profile.fingerprint
            return opened.copy(headers = opened.headers + (AllohaEdgeHash.HEADER to fallback))
        }
        AllohaEdgeHash.manifestTokens = ticket.playlistTokens
        val track = opened.sources.audioTracks.let { tracks -> tracks.firstOrNull { it.isDefault } ?: tracks.first() }
        val selectedEntry = preferredQualityLabel?.let { label ->
            track.qualities[label]?.let { url -> label to url }
        } ?: track.qualities.entries.maxByOrNull {
            it.key.filter(Char::isDigit).toIntOrNull() ?: 0
        }?.toPair()
        val resolution = selectedEntry?.first?.filter(Char::isDigit).orEmpty().ifEmpty { "1080" }
        val manifestUrl = selectedEntry?.second.orEmpty()
        val origin = opened.headers["origin"] ?: iframeUrl

        val socket = IosAllohaPlaybackSocket(
            userAgent = environment.userAgent,
            origin = origin,
            analytics = analyticsTracker,
            positionMs = positionMs,
        )
        val reporter = opened.viewTicket?.let { view ->
            startViewReporter(
                view = view,
                stream = IosAllohaPlayedStream(
                    manifestUrl = manifestUrl,
                    audioLabel = track.label,
                    qualityHeight = resolution.toIntOrNull() ?: 0,
                ),
                iframeUrl = iframeUrl,
                origin = origin,
                timing = positionMs to durationMs,
            )
        }
        sessionLock.lock()
        try {
            activeSocket = socket
            activeReporter = reporter
        } finally {
            sessionLock.unlock()
        }
        AllohaEdgeHash.onTrackChanged = { newResolution, newAudioId ->
            socket.updateTrack(newResolution, newAudioId)
        }
        val hash = try {
            socket.open(ticket, resolution = resolution, audioId = track.id)
        } catch (cancelled: CancellationException) {
            releaseSession()
            throw cancelled
        }
        analyticsTracker.log(LOG_TAG) { "ios ws first edge_hash=${hash != null}" }
        val token = hash ?: ticket.playlistTokens.firstOrNull() ?: profile.fingerprint
        return opened.copy(headers = opened.headers + (AllohaEdgeHash.HEADER to token))
    }

    private fun startViewReporter(
        view: AllohaViewTicket,
        stream: IosAllohaPlayedStream,
        iframeUrl: String,
        origin: String,
        timing: Pair<() -> Long, () -> Long>,
    ): IosAllohaViewReporter = IosAllohaViewReporter(
        httpClient = httpClient,
        ticket = view,
        iframeUrl = iframeUrl,
        origin = origin,
        userAgent = environment.userAgent,
        profile = environment.clientProfile,
        stream = stream,
        positionMs = timing.first,
        durationMs = timing.second,
        analytics = analyticsTracker,
    ).apply { start() }

    private suspend fun openWithRetry(
        iframeUrl: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): AllohaOpenedSession {
        var lastError: Exception? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) {
                onStatus(PlayerStreamResolveStatus.Retrying)
                delay(RETRY_DELAY_MS)
            }
            try {
                onStatus(PlayerStreamResolveStatus.ParsingPage)
                return openSession(iframeUrl)
            } catch (error: AllohaSourceUnavailableException) {
                throw error
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                analyticsTracker.log(LOG_TAG) {
                    "ios open attempt ${attempt + 1}/$MAX_ATTEMPTS failed: ${error.message}"
                }
                lastError = error
            }
        }
        throw checkNotNull(lastError)
    }

    private suspend fun openSession(iframeUrl: String): AllohaOpenedSession {
        val userAgent = environment.userAgent
        val fingerprint = environment.clientProfile.fingerprint
        val page = fetchPage(iframeUrl, userAgent)
        val viewporti = checkNotNull(VIEWPORTI.find(page)?.groupValues?.get(1)) {
            "Alloha: viewporti seed is missing"
        }
        val parsedIframe = Url(iframeUrl)
        val token = checkNotNull(parsedIframe.parameters["token"]) {
            "Alloha: token is missing in iframe url"
        }
        val activeId = checkNotNull(parseActiveId(page)) {
            "Alloha: active media id is missing"
        }
        val origin = "${parsedIframe.protocol.name}://${parsedIframe.host.lowercase()}"
        val pageParams = parsePageParams(page)
        val authHeader = authorizationHeader(origin, page, iframeUrl, userAgent)
        val headers = allohaCdnHeaders(origin, userAgent) + authHeader
        val bnsi = fetchBnsi(
            origin = origin,
            iframeUrl = iframeUrl,
            activeId = activeId,
            token = token,
            borth = allohaBorthHeader(fingerprint, viewporti),
            refToken = pageParams?.refToken,
            loadId = pageParams?.loadId,
            userAgent = userAgent,
        )
        val socketTicket = parseSocketTicket(bnsi)
        val probeToken = socketTicket?.playlistTokens?.firstOrNull() ?: fingerprint
        val probeHeaders = headers + (AllohaEdgeHash.HEADER to probeToken)
        val picker = AllohaMirrorPicker { url -> isMirrorReachable(url, probeHeaders) }
        var pickedMirrorSummary: String? = null
        val sources = parseSources(bnsi, analyticsTracker) { mirrors ->
            picker.pick(mirrors).also { picked ->
                val pickedIdx = mirrors.indexOf(picked).coerceAtLeast(0)
                pickedMirrorSummary = "${pickedIdx + 1}/${mirrors.size}"
                analyticsTracker.log(LOG_TAG) { "ios mirrors=${mirrors.size} picked=$pickedMirrorSummary" }
            }
        }
        return AllohaOpenedSession(
            sources = sources,
            headers = headers,
            socketTicket = socketTicket,
            viewTicket = pageParams?.toViewTicket(activeId),
            authKeyPresent = authHeader.isNotEmpty(),
            mirrorPicked = pickedMirrorSummary,
        )
    }

    private fun isMirrorReachable(
        url: String,
        headers: Map<String, String>,
    ): Boolean = runCatching {
        runBlocking {
            withTimeoutOrNull(MIRROR_PROBE_TIMEOUT_MS) {
                httpClient.getText(url = url, headers = headers).isSuccess
            } == true
        }
    }.getOrDefault(false)

    private suspend fun fetchPage(
        iframeUrl: String,
        userAgent: String,
    ): String {
        val response = httpClient.getText(
            url = iframeUrl,
            headers = mapOf(
                "Referer" to PAGE_REFERER,
                HttpHeaderNames.USER_AGENT to userAgent,
                "Accept-Language" to ACCEPT_LANGUAGE,
            ),
        )
        if (response.statusCode == HTTP_NOT_FOUND) {
            val reason = allohaErrorPageReason(response.body)
            throw AllohaSourceUnavailableException("player page HTTP 404" + reason?.let { ": $it" }.orEmpty())
        }
        if (!response.isSuccess) {
            throw IllegalStateException("Alloha: player page HTTP ${response.statusCode}")
        }
        return response.body
    }

    private suspend fun authorizationHeader(
        origin: String,
        page: String,
        iframeUrl: String,
        userAgent: String,
    ): Map<String, String> {
        val path = APP_SCRIPT.find(page)?.groupValues?.get(1) ?: return emptyMap()
        val scriptUrl = if (path.startsWith("http")) path else origin + "/" + path.trimStart('.', '/')
        val cached = apiKeyCacheMutex.withLock { apiKeyCache[scriptUrl] }
        val key = cached ?: run {
            val response = runCatching {
                httpClient.getText(
                    url = scriptUrl,
                    headers = mapOf(
                        HttpHeaderNames.USER_AGENT to userAgent,
                        "Referer" to iframeUrl,
                        "Accept-Language" to ACCEPT_LANGUAGE,
                    ),
                )
            }.getOrNull()
            val extracted = response?.takeIf { it.isSuccess }?.body?.let { API_KEY.find(it)?.groupValues?.get(1) }
            if (extracted != null) {
                apiKeyCacheMutex.withLock { apiKeyCache[scriptUrl] = extracted }
            }
            extracted
        }
        return key?.let { mapOf("authorizations" to "Bearer $it") }.orEmpty()
    }

    private suspend fun fetchBnsi(
        origin: String,
        iframeUrl: String,
        activeId: Long,
        token: String,
        borth: String,
        refToken: String?,
        loadId: String?,
        userAgent: String,
    ): String {
        val formBody = buildString {
            append("token=").append(token.encodeURLParameter())
            append("&av1=false&autoplay=0&audio=&subtitle=")
            refToken?.takeIf(String::isNotBlank)?.let { append("&_ref=").append(it.encodeURLParameter()) }
            loadId?.takeIf(String::isNotBlank)?.let { append("&lid=").append(it.encodeURLParameter()) }
        }
        val response = httpClient.postText(
            url = "$origin/bnsi/movies/$activeId",
            body = formBody,
            headers = mapOf(
                HttpHeaderNames.USER_AGENT to userAgent,
                "Borth" to borth,
                "Referer" to iframeUrl,
                "Origin" to origin,
                "X-Requested-With" to "XMLHttpRequest",
                "Accept-Language" to ACCEPT_LANGUAGE,
                "Content-Type" to "application/x-www-form-urlencoded",
            ),
        )
        if (!response.isSuccess) {
            throw IllegalStateException("Alloha: bnsi HTTP ${response.statusCode}")
        }
        if (response.body.isBlank()) {
            throw IllegalStateException("Alloha: bnsi answered with an empty body")
        }
        return response.body
    }

    private fun parsePageParams(page: String): PageUserParams? {
        val block = USER_PARAM.find(page)?.value ?: return null
        val token = PARAM_TOKEN.find(block)?.groupValues?.get(1) ?: return null
        val domain = PARAM_DOMAIN.find(block)?.groupValues?.get(1) ?: return null
        val refToken = PARAM_REF_TOKEN.find(block)?.groupValues?.get(1)?.takeIf(String::isNotBlank)
        val loadId = PARAM_LOAD_ID.find(block)?.groupValues?.get(1)?.takeIf(String::isNotBlank)
        return PageUserParams(token = token, domain = domain, refToken = refToken, loadId = loadId)
    }

    private fun parseSocketTicket(bnsi: String): AllohaSocketTicket? {
        val root = runCatching { Json.parseToJsonElement(bnsi).jsonObject }.getOrNull() ?: return null
        val url = root.optStringOrNull("pnr") ?: return null
        val key = root.optStringOrNull("pnk") ?: return null
        val windowSeconds = root.optInt("pnw", 0).coerceAtLeast(0)
        val playlistTokens = buildList {
            val array = root.optJsonArray("pnc") ?: return@buildList
            for (index in 0 until array.size) {
                array.optString(index).takeIf(String::isNotBlank)?.let(::add)
            }
        }
        return AllohaSocketTicket(
            url = url,
            key = key,
            windowSeconds = windowSeconds,
            playlistTokens = playlistTokens,
        )
    }

    private fun parseActiveId(page: String): Long? {
        val literal = FILE_LIST.find(page)?.groupValues?.get(2) ?: return null
        val json = literal.replace("\\\"", "\"").replace("\\\\", "\\")
        return runCatching {
            Json.parseToJsonElement(json).jsonObject.optJsonObject("active")?.optLongOrNull("id")
        }.getOrNull()
    }

    private data class PageUserParams(
        val token: String,
        val domain: String,
        val refToken: String?,
        val loadId: String?,
    ) {
        fun toViewTicket(activeId: Long): AllohaViewTicket = AllohaViewTicket(
            token = token,
            domain = domain,
            fileId = activeId.toString(),
            loadId = loadId,
        )
    }

    private companion object {
        const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR
        const val MAX_ATTEMPTS = 2
        const val RETRY_DELAY_MS = 500L
        const val MIRROR_PROBE_TIMEOUT_MS = 4_000L
        const val MAX_REASON_LENGTH = 80
        const val HTTP_NOT_FOUND = 404
        const val PAGE_REFERER = "https://ru.yummyani.me/"
        const val ACCEPT_LANGUAGE = "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7"
        val APP_SCRIPT = Regex("""<script[^>]+src=["']([^"']*/app\.[^"']*\.js[^"']*)["']""")
        val API_KEY = Regex("""['"]([a-zA-Z0-9]{340,420})['"]""")
        val USER_PARAM = Regex("""userParam\s*=\s*\{[^}]*\}""")
        val PARAM_TOKEN = Regex("token:\\s*'([^']+)'")
        val PARAM_DOMAIN = Regex("domain:\\s*'([^']*)'")
        val PARAM_REF_TOKEN = Regex("refToken:\\s*'([^']*)'")
        val PARAM_LOAD_ID = Regex("loadId:\\s*'([^']*)'")
        val VIEWPORTI = Regex("""<meta\s+name="viewporti"\s+content="([^"]+)"""")
        val FILE_LIST = Regex(
            """const\s+fileList\s*=\s*JSON\.parse\(\s*(["'`])(.*?)\1\s*\)""",
            RegexOption.DOT_MATCHES_ALL,
        )
    }
}
