// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.alloha.data.extractor

import android.content.Context
import android.content.res.Configuration
import android.os.Build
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
import su.afk.yummy.tv.core.network.di.AllohaOkHttp
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor
import su.afk.yummy.tv.feature.player.extractor.common.logExtractorFailure
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Opens Alloha's HLS session over plain HTTP - see [AllohaHttpSessionOpener] for the round trip and
 * `docs/alloha-player.md` for the whole picture. Alloha never hands out a URL in the site's
 * catalog; the ladder of CDN URLs comes from its `bnsi` call and plays with the session's headers,
 * which the player passes on as they are.
 *
 * This class only orchestrates: it opens the session with a retry and builds
 * a stream that carries every dubbing's ladder (see [buildAllohaStream]).
 */
@Singleton
internal class AllohaExtractor @Inject constructor(
    private val analyticsTracker: AnalyticsTracker,
    @AllohaOkHttp private val httpClient: OkHttpClient,
) : PlayerStreamExtractor {
    @Volatile
    private var appContext: Context? = null

    // Android WebView UA built from Build.* and a per-install seeded Chrome version from a pool of
    // real WebView releases (no android.webkit.WebView dependency or Chromium startup).
    private val sessionUserAgent: String by lazy {
        buildSystemWebViewUserAgent(appContext)
    }

    // Read once per process; the seed behind it is saved per install.
    private val clientProfile: AllohaClientProfile by lazy {
        allohaClientProfile(requireNotNull(appContext), sessionUserAgent)
    }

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
            appPackageName = appContext?.packageName,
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

    override suspend fun extract(
        request: PlayerStreamRequest,
        context: Context,
    ): PlayerStreamResolveResult {
        val iframeUrl = request.iframeUrl
        appContext = context.applicationContext
        request.onStatus(PlayerStreamResolveStatus.OpeningSession)
        val opened = try {
            withContext(Dispatchers.IO) { openWithRetry(iframeUrl, request.onStatus) }
        } catch (error: AllohaSourceUnavailableException) {
            analyticsTracker.logExtractorFailure("Alloha", iframeUrl, error.message ?: "no source")
            // error.message is an internal debug reason (already logged above), not user-facing
            // text - the presentation layer supplies that.
            return PlayerStreamResolveResult.Unavailable(message = null)
        } catch (error: IOException) {
            analyticsTracker.logExtractorFailure("Alloha", iframeUrl, error.message ?: "invalid response")
            // Причина в тексте нужна для отчётов: без неё не отличить таймаут от HTTP 403 у bnsi.
            return PlayerStreamResolveResult.Failed("Alloha: session was not opened (${error.sessionFailureReason()})")
        }
        request.onStatus(PlayerStreamResolveStatus.RequestingStream)
        // A WebView adds the app package as X-Requested-With to its requests, media ones included.
        // REQUEST_MARKER is stripped by PlayerDataSourceFactory before hitting the network.
        val identified = opened.copy(
            headers = opened.headers +
                ("x-requested-with" to context.packageName) +
                (AllohaEdgeHash.REQUEST_MARKER to "1"),
        )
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

    /**
     * Opens the player's WebSocket and puts the `edge_hash` it hands out into the media headers as
     * `Accepts-Controls`. A socket that does not answer leaves the session as it was: the raw links
     * played without it before.
     */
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
            val origin = opened.headers["origin"] ?: iframeUrl
            AllohaViewReporter(
                client = httpClient,
                ticket = view,
                stream = AllohaPlayedStream(
                    manifestUrl = manifestUrl,
                    audioLabel = track.label,
                    qualityHeight = resolution.toIntOrNull() ?: 0,
                ),
                iframeUrl = iframeUrl,
                origin = origin,
                userAgent = sessionUserAgent,
                profile = clientProfile,
                positionMs = positionMs,
                durationMs = durationMs,
                analytics = analyticsTracker,
            ).also { it.start() }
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
            // The player went away while the socket was opening: nobody will release it later.
            releaseSession()
            throw cancelled
        }
        analyticsTracker.log(LOG_TAG) { "ws first edge_hash=${hash != null}" }
        return if (hash == null) opened else opened.copy(headers = opened.headers + (AllohaEdgeHash.HEADER to hash))
    }

    /** One more attempt for a transient failure; a missing source is final and is not retried. */
    private suspend fun openWithRetry(
        iframeUrl: String,
        onStatus: (PlayerStreamResolveStatus) -> Unit,
    ): AllohaOpenedSession {
        var lastError: IOException? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) {
                onStatus(PlayerStreamResolveStatus.Retrying)
                delay(RETRY_DELAY_MS)
            }
            try {
                onStatus(PlayerStreamResolveStatus.ParsingPage)
                return opener.open(iframeUrl)
            } catch (error: AllohaSourceUnavailableException) {
                throw error
            } catch (error: IOException) {
                analyticsTracker.log(LOG_TAG) { "open attempt ${attempt + 1}/$MAX_ATTEMPTS failed: ${error.message}" }
                lastError = error
            }
        }
        throw checkNotNull(lastError)
    }

    // Да - дичь но работает ведь, если будет желание переписать кидайте PR, я не против но главное проверьте все раз 20
    private companion object {
        const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR
        val CHROME_MAJOR = Regex("""Chrome/(\d+)""")

        // Запасной UA, если на устройстве не удалось прочитать Build.*.
        const val FALLBACK_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:159.0) Gecko/20100101 Firefox/159.0"
        const val TABLET_MIN_WIDTH_DP = 600
        const val MAX_ATTEMPTS = 2
        const val RETRY_DELAY_MS = 500L
        const val MAX_REASON_LENGTH = 80

        /** Реальные релизные версии Android System WebView: выбирается одна на установку по seed. */
        val WEBVIEW_CHROME_VERSIONS = listOf(
            "131.0.6778.200",
            "132.0.6834.163",
            "133.0.6943.137",
            "134.0.6998.135",
            "135.0.7049.111",
            "136.0.7103.125",
        )

        /**
         * Собирает стандартный UA Android WebView из `Build.*` и детерминированной версии Chrome
         * на установку — вообще без обращения к `android.webkit.WebView`.
         */
        fun buildSystemWebViewUserAgent(context: Context?): String {
            val release = Build.VERSION.RELEASE?.takeIf { it.isNotBlank() } ?: return FALLBACK_USER_AGENT
            val model = Build.MODEL?.takeIf { it.isNotBlank() } ?: return FALLBACK_USER_AGENT
            val buildId = Build.ID?.takeIf { it.isNotBlank() } ?: return FALLBACK_USER_AGENT
            val seed = context?.let(::allohaInstallSeed)?.toInt() ?: 0
            val chromeVersion = WEBVIEW_CHROME_VERSIONS[Math.floorMod(seed, WEBVIEW_CHROME_VERSIONS.size)]
            val isMobile = context?.resources?.configuration?.let { cfg ->
                val isTv = (cfg.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
                !isTv && cfg.smallestScreenWidthDp < TABLET_MIN_WIDTH_DP
            } ?: true
            val mobileToken = if (isMobile) " Mobile" else ""
            return "Mozilla/5.0 (Linux; Android $release; $model Build/$buildId; wv) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/$chromeVersion$mobileToken Safari/537.36"
        }

        /**
         * Наши ошибки открытия уже несут текст вида «Alloha: bnsi HTTP 403» — префикс снимаем;
         * у сетевых (OkHttp) добавляем имя класса: оно из java.io/java.net и R8 его не переименует.
         */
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
