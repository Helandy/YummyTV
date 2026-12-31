// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.core.common.player

import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndIncrement
import kotlin.concurrent.atomics.incrementAndFetch

@OptIn(ExperimentalAtomicApi::class)
class AtomicIntCounter(initial: Int = 0) {
    private val value = AtomicInt(initial)

    fun get(): Int = value.load()
    fun set(newValue: Int) = value.store(newValue)
    fun incrementAndGet(): Int = value.incrementAndFetch()
    fun getAndIncrement(): Int = value.fetchAndIncrement()
}

@OptIn(ExperimentalAtomicApi::class)
class AtomicLongCounter(initial: Long = 0L) {
    private val value = AtomicLong(initial)

    fun get(): Long = value.load()
    fun set(newValue: Long) = value.store(newValue)
    fun addAndGet(delta: Long): Long = value.addAndFetch(delta)
}

/**
 * The newest `edge_hash` Alloha's player WebSocket handed out, plus lightweight live session
 * diagnostics shared across `source:alloha:data`, `feature:player:ui-common-android`, and
 * `feature:player:presentation`. One playback at a time uses it.
 */
object AllohaEdgeHash {
    const val HEADER = "accepts-controls"

    const val REQUEST_MARKER = "x-yummy-alloha-session"

    @Volatile
    var current: String? = null

    /** Latest `playlist_hash` from WS `config_update`, used for `.m3u8` manifest requests. */
    @Volatile
    var playlistHash: String? = null

    /** Pool of manifest tokens (`pnc`) from `bnsi`, rotated when `playlist_hash` is absent. */
    @Volatile
    var manifestTokens: List<String> = emptyList()

    private val manifestTokenCursor = AtomicIntCounter(0)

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
    val bytesLoaded = AtomicLongCounter(0L)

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

    val wsHashCount = AtomicIntCounter(0)
    val wsReconnects = AtomicIntCounter(0)

    @Volatile
    var reporterEventsHttp: Int = 0

    @Volatile
    var reporterStatHttp: Int = 0

    @Volatile
    var reporterRestricted: Boolean = false

    fun tokenForRequest(url: String): String? = if (isManifestUrl(url)) {
        manifestToken()
    } else {
        awaitStreamToken?.invoke()
        current ?: fingerprintFallback
    }

    private fun manifestToken(): String? {
        playlistHash?.let { return it }
        val pool = manifestTokens
        if (pool.isNotEmpty()) {
            val raw = manifestTokenCursor.getAndIncrement()
            val index = ((raw % pool.size) + pool.size) % pool.size
            return pool[index]
        }
        return fingerprintFallback ?: current
    }

    fun advanceManifestCursor() {
        manifestTokenCursor.incrementAndGet()
    }

    fun isManifestUrl(url: String): Boolean = MANIFEST_URL_REGEX.containsMatchIn(url)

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

    fun diagnosticSummary(nowMs: Long = currentEpochMillis()): String {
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
