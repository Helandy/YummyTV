// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.core.common.player

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * The newest `edge_hash` Alloha's player WebSocket handed out, plus lightweight live session
 * diagnostics shared across `source:alloha:data`, `feature:player:ui-common-android`, and
 * `feature:player:presentation`. One playback at a time uses it.
 */
object AllohaEdgeHash {
    const val HEADER = "accepts-controls"

    /**
     * Internal request marker added by `AllohaExtractor` and stripped by `PlayerDataSourceFactory`
     * before hitting the network, so Alloha requests are recognized even when the initial WebSocket
     * `edge_hash` did not arrive within the startup timeout.
     */
    const val REQUEST_MARKER = "x-yummy-alloha-session"

    @Volatile
    var current: String? = null

    /** Latest `playlist_hash` from WS `config_update`, used for `.m3u8` manifest requests. */
    @Volatile
    var playlistHash: String? = null

    /** Pool of manifest tokens (`pnc`) from `bnsi`, rotated when `playlist_hash` is absent. */
    @Volatile
    var manifestTokens: List<String> = emptyList()

    private val manifestTokenCursor = AtomicInteger(0)

    /** Client fingerprint fallback for `Accepts-Controls` when no WS/manifest token is available yet. */
    @Volatile
    var fingerprintFallback: String? = null

    /**
     * Blocking gate called on OkHttp IO threads before segment requests: mirrors `waitStreamToken()`
     * in Alloha's player script when a token refresh or track switch is in flight.
     */
    @Volatile
    var awaitStreamToken: (() -> Unit)? = null

    /** Bytes of media the player has loaded from the CDN in this playback; reported to Alloha as `bytesLoadedTotal`. */
    val bytesLoaded = AtomicLong(0L)

    /** Callback registered by the active `AllohaPlaybackSocket` to send `playback_start` on track/quality switches. */
    @Volatile
    var onTrackChanged: ((resolution: String?, audioId: String?) -> Unit)? = null

    @Volatile
    var authKeyPresent: Boolean = false

    @Volatile
    var mirrorPicked: String? = null

    @Volatile
    var wsState: String = WS_STATE_NONE

    @Volatile
    var wsStartedAtMs: Long = 0L

    val wsHashCount = AtomicInteger(0)
    val wsReconnects = AtomicInteger(0)

    @Volatile
    var reporterEventsHttp: Int = 0

    @Volatile
    var reporterStatHttp: Int = 0

    @Volatile
    var reporterRestricted: Boolean = false

    /**
     * Returns the `Accepts-Controls` token for [url]:
     * - for `.m3u8` playlists: `playlist_hash`, else round-robin from `pnc`, else `edge_hash` / fingerprint;
     * - for media segments: waits on [awaitStreamToken] if a refresh is pending, then returns `edge_hash` / fingerprint.
     */
    fun tokenForRequest(url: String): String? {
        if (isManifestUrl(url)) {
            playlistHash?.let { return it }
            val pool = manifestTokens
            if (pool.isNotEmpty()) {
                val index = Math.floorMod(manifestTokenCursor.getAndIncrement(), pool.size)
                return pool[index]
            }
            return fingerprintFallback ?: current
        }
        awaitStreamToken?.invoke()
        return current ?: fingerprintFallback
    }

    /** Advances the `pnc` rotation cursor when a new WS config arrives without `playlist_hash` or on track switch. */
    fun advanceManifestCursor() {
        manifestTokenCursor.incrementAndGet()
    }

    /** Matches `.m3u8` playlists the same way Alloha's `xhrSetup`/`fetchSetup` checks them. */
    fun isManifestUrl(url: String): Boolean = MANIFEST_URL_REGEX.containsMatchIn(url)

    /** Resets per-session live state and diagnostics when a session is released or replaced. */
    fun resetDiagnostics() {
        current = null
        playlistHash = null
        manifestTokens = emptyList()
        manifestTokenCursor.set(0)
        fingerprintFallback = null
        awaitStreamToken = null
        bytesLoaded.set(0L)
        onTrackChanged = null
        authKeyPresent = false
        mirrorPicked = null
        wsState = WS_STATE_NONE
        wsStartedAtMs = 0L
        wsHashCount.set(0)
        wsReconnects.set(0)
        reporterEventsHttp = 0
        reporterStatHttp = 0
        reporterRestricted = false
    }

    /**
     * Compact, token-free snapshot of the live Alloha session for error reports.
     * Example: `auth=1 ws=open(343s,hashes=2,rec=0,hash=1) rep=200/200 mirror=2/2 bytes=48210344`.
     */
    fun diagnosticSummary(nowMs: Long = System.currentTimeMillis()): String {
        val wsAgeSec = wsStartedAtMs.takeIf { it > 0L }?.let { ((nowMs - it) / 1_000L).coerceAtLeast(0L) }
        val wsDetail = if (wsAgeSec != null) {
            "$wsState(${wsAgeSec}s,hashes=${wsHashCount.get()},rec=${wsReconnects.get()},hash=${if (current != null) 1 else 0})"
        } else {
            "$wsState(hashes=${wsHashCount.get()},rec=${wsReconnects.get()},hash=${if (current != null) 1 else 0})"
        }
        val repDetail = buildString {
            append(reporterEventsHttp.takeIf { it > 0 } ?: "-")
            append('/')
            append(reporterStatHttp.takeIf { it > 0 } ?: "-")
            if (reporterRestricted) append('!')
        }
        return "auth=${if (authKeyPresent) 1 else 0} " +
            "ws=$wsDetail " +
            "rep=$repDetail " +
            "mirror=${mirrorPicked ?: "-"} " +
            "bytes=${bytesLoaded.get()}"
    }

    const val WS_STATE_NONE = "none"
    const val WS_STATE_OPEN = "open"
    const val WS_STATE_CLOSED = "closed"
    const val WS_STATE_FAILED = "failed"

    private val MANIFEST_URL_REGEX = Regex("""\.m3u8(\?|$)""", RegexOption.IGNORE_CASE)
}
