// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.alloha.data.extractor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.isAllohaPlayerUrl
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import java.io.IOException

/**
 * Opens Alloha's HLS session over plain HTTP - see [AllohaHttpSessionOpener] for the round trip and
 * `docs/alloha-player.md` for the whole picture. Alloha never hands out a URL in the site's
 * catalog; the ladder of CDN URLs comes from its `bnsi` call and plays with the session's headers,
 * which the player passes on as they are.
 *
 * This class only orchestrates: it opens the session with a retry and builds
 * a stream that carries every dubbing's ladder (see [buildAllohaStream]).
 */
internal class AllohaExtractor(
    private val analyticsTracker: AnalyticsTracker,
    private val httpClient: OkHttpClient,
    private val environment: AllohaPlatformEnvironment,
) : PlayerStreamExtractor {

    private val sessionUserAgent: String
        get() = environment.userAgent

    private val clientProfile: AllohaClientProfile
        get() = environment.clientProfile

    // One playback at a time: opening a session replaces the previous socket, leaving the player closes it.
    private val sessionLock = Any()
    private var activeSocket: AllohaPlaybackSocket? = null
    private var activeReporter: AllohaViewReporter? = null

    private val opener: AllohaHttpSessionOpener by lazy {
        AllohaHttpSessionOpener(
            client = httpClient,
            userAgent = sessionUserAgent,
            fingerprint = clientProfile.fingerprint,
            analytics = analyticsTracker,
            appPackageName = environment.appPackageName,
        )
    }

    override fun supports(url: String): Boolean = url.isAllohaPlayerUrl()

    /**
     * Closes the socket and the view reporter of the last session. Without this they outlive the player:
     * the WebSocket pings every 20 s and the reporter posts `/events` every 30 s until the next Alloha
     * playback, keeping the radio awake in the background.
     */
    override fun releaseSession(): Boolean {
        val (socket, reporter) = synchronized(sessionLock) {
            val current = activeSocket to activeReporter
            activeSocket = null
            activeReporter = null
            current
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

    override val reportsOwnProgress: Boolean = true

    override suspend fun extract(request: PlayerStreamRequest): PlayerStreamResolveResult {
        val iframeUrl = request.iframeUrl
        request.onStatus(PlayerStreamResolveStatus.OpeningSession)
        val opened = try {
            withContext(Dispatchers.IO) { openWithRetry(iframeUrl, request.onStatus) }
        } catch (error: AllohaSourceUnavailableException) {
            analyticsTracker.logExtractorFailure("Alloha", iframeUrl, error.message ?: "no source")
            return PlayerStreamResolveResult.Unavailable(message = null)
        } catch (error: IOException) {
            analyticsTracker.logExtractorFailure("Alloha", iframeUrl, error.message ?: "invalid response")
            return PlayerStreamResolveResult.Failed("Alloha: session was not opened (${error.sessionFailureReason()})")
        }
        request.onStatus(PlayerStreamResolveStatus.RequestingStream)
        val extraHeaders = buildMap {
            environment.appPackageName?.let { put("x-requested-with", it) }
            put(AllohaEdgeHash.REQUEST_MARKER, "1")
        }
        val identified = opened.copy(headers = opened.headers + extraHeaders)
        return buildAllohaStream(
            withSocket(
                opened = identified,
                iframeUrl = iframeUrl,
                preferredQualityLabel = request.autoQualityLabel,
                positionMs = request.positionMs,
                durationMs = request.durationMs,
            ),
            request.autoQualityLabel,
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
        AllohaEdgeHash.authKeyPresent = opened.authKeyPresent
        AllohaEdgeHash.mirrorPicked = opened.mirrorPicked
        AllohaEdgeHash.fingerprintFallback = clientProfile.fingerprint
        val ticket = opened.socketTicket ?: return opened
        AllohaEdgeHash.manifestTokens = ticket.playlistTokens
        val track = opened.sources.audioTracks.let { tracks -> tracks.firstOrNull { it.isDefault } ?: tracks.first() }
        val selectedEntry = preferredQualityLabel?.let { label ->
            track.qualities[label]?.let { url -> label to url }
        } ?: track.qualities.entries.maxByOrNull {
            it.key.filter(Char::isDigit).toIntOrNull() ?: 0
        }?.toPair()
        val resolution = selectedEntry?.first
            ?.filter(Char::isDigit).orEmpty().ifEmpty { "1080" }
        val manifestUrl = selectedEntry?.second.orEmpty()
        analyticsTracker.log(LOG_TAG) {
            val chromeMajor = CHROME_MAJOR.find(sessionUserAgent)?.groupValues?.get(1) ?: "-"
            "session start uaChrome=$chromeMajor resolution=$resolution audioId=${track.id} " +
                "authKey=${opened.authKeyPresent} mirror=${opened.mirrorPicked ?: "-"}"
        }
        val socket = AllohaPlaybackSocket(
            client = httpClient,
            userAgent = sessionUserAgent,
            origin = opened.headers["origin"] ?: iframeUrl,
            analytics = analyticsTracker,
            positionMs = positionMs,
        )
        val reporter = opened.viewTicket?.let { view ->
            startViewReporter(
                view = view,
                stream = AllohaPlayedStream(
                    manifestUrl = manifestUrl,
                    audioLabel = track.label,
                    qualityHeight = resolution.toIntOrNull() ?: 0,
                ),
                iframeUrl = iframeUrl,
                origin = opened.headers["origin"] ?: iframeUrl,
                timing = positionMs to durationMs,
            )
        }
        synchronized(sessionLock) {
            activeSocket = socket
            activeReporter = reporter
        }
        AllohaEdgeHash.onTrackChanged = { newResolution, newAudioId ->
            socket.updateTrack(newResolution, newAudioId)
        }
        AllohaEdgeHash.awaitStreamToken = socket::awaitFreshToken
        val hash = try {
            socket.open(ticket, resolution = resolution, audioId = track.id)
        } catch (cancelled: CancellationException) {
            releaseSession()
            throw cancelled
        }
        analyticsTracker.log(LOG_TAG) { "ws first edge_hash=${hash != null}" }
        return if (hash == null) opened else opened.copy(headers = opened.headers + (AllohaEdgeHash.HEADER to hash))
    }

    private fun startViewReporter(
        view: AllohaViewTicket,
        stream: AllohaPlayedStream,
        iframeUrl: String,
        origin: String,
        timing: Pair<() -> Long, () -> Long>,
    ): AllohaViewReporter = AllohaViewReporter(
        client = httpClient,
        ticket = view,
        stream = stream,
        iframeUrl = iframeUrl,
        origin = origin,
        userAgent = sessionUserAgent,
        profile = clientProfile,
        positionMs = timing.first,
        durationMs = timing.second,
        analytics = analyticsTracker,
    ).apply { start() }

    private suspend fun openWithRetry(
        iframeUrl: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): AllohaOpenedSession {
        var lastError: IOException? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) {
                onStatus(PlayerStreamResolveStatus.Retrying)
                delay(RETRY_DELAYS_MS.getOrElse(attempt - 1) { RETRY_DELAYS_MS.last() })
            }
            try {
                onStatus(PlayerStreamResolveStatus.ParsingPage)
                return opener.open(iframeUrl)
            } catch (error: IOException) {
                analyticsTracker.log(LOG_TAG) { "open attempt ${attempt + 1}/$MAX_ATTEMPTS failed: ${error.message}" }
                if (!error.isRetryableOpenError()) throw error
                lastError = error
            }
        }
        throw checkNotNull(lastError)
    }

    private companion object {
        const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR
        val CHROME_MAJOR = Regex("""Chrome/(\d+)""")
        const val MAX_ATTEMPTS = 3
        val RETRY_DELAYS_MS = longArrayOf(500L, 1_500L)
        const val MAX_REASON_LENGTH = 80
        val RETRYABLE_HTTP_STATUS = Regex("""\bHTTP\s+5(?:0[0-4]|2[0-6])\b""", RegexOption.IGNORE_CASE)

        fun IOException.isRetryableOpenError(): Boolean {
            val msg = message.orEmpty()
            if (!msg.startsWith("Alloha: ")) return true
            return RETRYABLE_HTTP_STATUS.containsMatchIn(msg) || msg.contains("empty body", ignoreCase = true)
        }

        fun IOException.sessionFailureReason(): String {
            val text = message.orEmpty().removePrefix("Alloha: ").trim()
            val ownError = message.orEmpty().startsWith("Alloha: ")
            val reason = when {
                ownError -> text
                text.isEmpty() -> javaClass.simpleName
                else -> "${javaClass.simpleName}: $text"
            }
            return reason.take(MAX_REASON_LENGTH)
        }
    }
}
