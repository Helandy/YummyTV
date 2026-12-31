// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.alloha.data.extractor

import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSURLSessionWebSocketCloseCode
import platform.Foundation.NSURLSessionWebSocketCloseCodeNormalClosure
import platform.Foundation.NSURLSessionWebSocketDelegateProtocol
import platform.Foundation.NSURLSessionWebSocketMessage
import platform.Foundation.NSURLSessionWebSocketTask
import platform.Foundation.setValue
import platform.darwin.NSObject
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.feature.player.extractor.common.optInt
import su.afk.yummy.tv.feature.player.extractor.common.optString
import kotlin.concurrent.AtomicInt
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Нативная iOS-реализация WebSocket-сессии Alloha поверх `NSURLSessionWebSocketTask`.
 * Полный паритет с JVM `AllohaPlaybackSocket`: шлёт `playback_start`, отслеживает
 * `resumed`/`paused`/`seeked` по позиции, отправляет `playing` каждые 30 с, обновляет
 * `edge_hash` / `playlist_hash` из `config_update` и закрывается в `releaseSession()`.
 */
internal class IosAllohaPlaybackSocket(
    private val userAgent: String,
    private val origin: String,
    private val analytics: AnalyticsTracker,
    private val positionMs: () -> Long,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeTask: NSURLSessionWebSocketTask? = null

    @Volatile
    private var activeSession: NSURLSession? = null

    @Volatile
    private var activeDelegate: SocketDelegate? = null

    private val connectionGen = AtomicInt(0)

    @Volatile
    private var closed = false

    @Volatile
    private var ticket: AllohaSocketTicket? = null

    @Volatile
    private var resolution = DEFAULT_RESOLUTION

    @Volatile
    private var audioId = DEFAULT_AUDIO_ID

    private val startedAtMs = currentEpochMillis()
    private val firstEdgeHash = CompletableDeferred<String?>()
    private var heartbeat: Job? = null
    private var pingJob: Job? = null
    private var reconnect: Job? = null
    private var reconnectAttempts = 0

    @Volatile
    private var moving = false

    @Volatile
    private var windowMs = 0L

    @Volatile
    private var ttlMs = 0L

    @Volatile
    private var refreshAfterMs = DEFAULT_REFRESH_MS

    @Volatile
    private var lastTokenAtMs = 0L

    suspend fun open(
        ticket: AllohaSocketTicket,
        resolution: String,
        audioId: String,
    ): String? {
        this.ticket = ticket
        this.resolution = resolution
        this.audioId = audioId
        windowMs = ticket.windowSeconds * 1_000L
        ttlMs = 0L
        refreshAfterMs = if (windowMs > 0L) {
            max(MIN_REFRESH_MS, (windowMs * WINDOW_REFRESH_RATIO).toLong())
        } else {
            DEFAULT_REFRESH_MS
        }
        AllohaEdgeHash.wsStartedAtMs = startedAtMs
        connect()
        watchPlayerState()
        heartbeat = scope.launch {
            while (isActive && !closed) {
                delay(HEARTBEAT_MS)
                if (moving) {
                    send("playing", positionSeconds())
                    if (needsTokenRefresh()) {
                        send("playback_start", positionSeconds())
                    }
                }
            }
        }
        pingJob = scope.launch {
            while (isActive && !closed) {
                delay(PING_INTERVAL_MS)
                activeTask?.sendPingWithPongReceiveHandler { error ->
                    if (error != null && !closed) {
                        scheduleReconnect()
                    }
                }
            }
        }
        return withTimeoutOrNull(FIRST_HASH_TIMEOUT_MS) { firstEdgeHash.await() }
    }

    fun updateTrack(
        newResolution: String?,
        newAudioId: String?,
    ) {
        if (closed) return
        val normalizedRes = newResolution?.filter(Char::isDigit)?.takeIf(String::isNotBlank)
        val normalizedAudio = newAudioId?.takeIf(String::isNotBlank)
        val resChanged = normalizedRes != null && normalizedRes != resolution
        val audioChanged = normalizedAudio != null && normalizedAudio != audioId
        if (!resChanged && !audioChanged) return
        if (normalizedRes != null) resolution = normalizedRes
        if (normalizedAudio != null) audioId = normalizedAudio
        AllohaEdgeHash.playlistHash = null
        AllohaEdgeHash.advanceManifestCursor()
        analytics.log(LOG_TAG) {
            "ios ws track update resolution=$resolution audioId=$audioId pos=${positionSeconds()}s"
        }
        send("playback_start", positionSeconds())
    }

    private fun watchPlayerState() {
        scope.launch {
            var last = positionMs()
            while (isActive && !closed) {
                delay(STATE_POLL_MS)
                val position = positionMs()
                val jumped = abs(position - last) > SEEK_JUMP_MS
                val nowMoving = position != last && !jumped
                last = position
                if (jumped) send("seeked", position.coerceAtLeast(0L) / 1_000L)
                if (nowMoving != moving) {
                    moving = nowMoving
                    send(if (nowMoving) "resumed" else "paused", position.coerceAtLeast(0L) / 1_000L)
                }
            }
        }
    }

    fun close() {
        if (closed) return
        closed = true
        reconnect?.cancel()
        heartbeat?.cancel()
        pingJob?.cancel()
        activeTask?.cancelWithCloseCode(NSURLSessionWebSocketCloseCodeNormalClosure, reason = null)
        activeTask = null
        activeSession?.invalidateAndCancel()
        activeSession = null
        activeDelegate = null
        if (!firstEdgeHash.isCompleted) firstEdgeHash.complete(null)
        scope.cancel()
        analytics.log(LOG_TAG) { "ios ws closed after ${elapsedSeconds()}s" }
    }

    private fun needsTokenRefresh(nowMs: Long = currentEpochMillis()): Boolean {
        if (lastTokenAtMs <= 0L || AllohaEdgeHash.current == null) return false
        if (windowMs <= 0L) return false
        if (ttlMs in 1L..windowMs) return false
        return nowMs - lastTokenAtMs >= refreshAfterMs
    }

    private fun elapsedSeconds(): Long = (currentEpochMillis() - startedAtMs) / 1_000L

    private fun positionSeconds(): Long = positionMs().coerceAtLeast(0L) / 1_000L

    private fun connect() {
        val currentTicket = ticket ?: return
        if (closed) return
        activeTask?.cancel()
        activeSession?.invalidateAndCancel()

        val gen = connectionGen.addAndGet(1)
        val encodedSid = currentTicket.key.encodeURLParameter(spaceToPlus = false)
        val urlStr = "${currentTicket.url}?sid=$encodedSid&v=2.1&t=${currentEpochMillis()}"
        val nsUrl = NSURL.URLWithString(urlStr) ?: return
        val request = NSMutableURLRequest.requestWithURL(nsUrl).apply {
            setValue(userAgent, forHTTPHeaderField = HttpHeaderNames.USER_AGENT)
            setValue(origin, forHTTPHeaderField = "Origin")
            setValue(ACCEPT_LANGUAGE, forHTTPHeaderField = "Accept-Language")
        }
        val delegate = SocketDelegate(gen)
        val session = NSURLSession.sessionWithConfiguration(
            configuration = NSURLSessionConfiguration.defaultSessionConfiguration,
            delegate = delegate,
            delegateQueue = NSOperationQueue(),
        )
        val task = session.webSocketTaskWithRequest(request)
        activeDelegate = delegate
        activeSession = session
        activeTask = task
        task.resume()
        // NSURLSessionWebSocketTask buffers send/receive until the 101 handshake finishes,
        // so queuing playback_start + receiveNext here avoids any race with didOpenWithProtocol.
        task.sendMessage(
            NSURLSessionWebSocketMessage(string = payload("playback_start", positionSeconds())),
        ) { error ->
            if (error != null && !closed && connectionGen.value == gen) {
                analytics.log(LOG_TAG) { "ios ws playback_start send failed: ${error.localizedDescription}" }
            }
        }
        receiveNext(task, gen)
    }

    private fun receiveNext(
        task: NSURLSessionWebSocketTask,
        gen: Int,
    ) {
        task.receiveMessageWithCompletionHandler { message, error ->
            if (error != null) {
                if (!closed && connectionGen.value == gen) {
                    AllohaEdgeHash.wsState = AllohaEdgeHash.WS_STATE_FAILED
                    analytics.log(LOG_TAG) {
                        "ios ws receive failed at ${elapsedSeconds()}s: ${error.localizedDescription}"
                    }
                    if (!firstEdgeHash.isCompleted) firstEdgeHash.complete(null)
                    scheduleReconnect()
                }
                return@receiveMessageWithCompletionHandler
            }
            message?.string?.let(::handleMessage)
            if (!closed && connectionGen.value == gen) {
                receiveNext(task, gen)
            }
        }
    }

    private fun handleMessage(text: String) {
        val message = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return
        val hash = message.optString("edge_hash").takeIf { it.isNotBlank() && it != "null" }
        if (message.optString("type") == "config_update" && hash != null) {
            val ttlSec = message.optInt("ttl", 0).coerceAtLeast(0)
            val playlistHash = message.optString("playlist_hash").takeIf { it.isNotBlank() && it != "null" }
            if (!closed) {
                lastTokenAtMs = currentEpochMillis()
                if (ttlSec > 0) {
                    ttlMs = ttlSec * 1_000L
                    refreshAfterMs = if (windowMs > 0L && ttlMs > windowMs) {
                        max(MIN_REFRESH_MS, windowMs - REFRESH_MARGIN_MS)
                    } else {
                        ttlMs
                    }
                }
                AllohaEdgeHash.current = hash
                val count = AllohaEdgeHash.wsHashCount.incrementAndGet()
                if (playlistHash != null) {
                    AllohaEdgeHash.playlistHash = playlistHash
                } else if (count > 1) {
                    AllohaEdgeHash.advanceManifestCursor()
                }
            }
            analytics.log(LOG_TAG) {
                "ios ws config_update at ${elapsedSeconds()}s pos=${positionSeconds()}s " +
                    "ttl=$ttlSec hash=${hash.take(HASH_LOG_CHARS)}"
            }
            if (!firstEdgeHash.isCompleted) firstEdgeHash.complete(hash)
        } else {
            analytics.log(LOG_TAG) { "ios ws message at ${elapsedSeconds()}s ${text.take(MESSAGE_LOG_CHARS)}" }
        }
    }

    private fun scheduleReconnect() {
        if (closed || reconnectAttempts >= MAX_RECONNECTS) return
        reconnect?.cancel()
        reconnect = scope.launch {
            val delayMs = min((1_000.0 * 1.5.pow(reconnectAttempts)).toLong(), MAX_RECONNECT_DELAY_MS)
            reconnectAttempts++
            AllohaEdgeHash.wsReconnects.incrementAndGet()
            delay(delayMs)
            connect()
        }
    }

    private fun send(
        type: String,
        timeSec: Long,
    ) {
        val task = activeTask
        if (task == null) {
            scheduleReconnect()
            return
        }
        task.sendMessage(NSURLSessionWebSocketMessage(string = payload(type, timeSec))) { error ->
            if (error != null && !closed) {
                scheduleReconnect()
            }
        }
    }

    private fun payload(
        type: String,
        timeSec: Long,
    ): String = """{"type":"$type","current_time":$timeSec,"resolution":"$resolution","track_id":"$audioId",""" +
        """"speed":1,"subtitle":-1,"ts":${currentEpochMillis()}}"""

    private inner class SocketDelegate(private val gen: Int) :
        NSObject(),
        NSURLSessionWebSocketDelegateProtocol {
        override fun URLSession(
            session: NSURLSession,
            webSocketTask: NSURLSessionWebSocketTask,
            didOpenWithProtocol: String?,
        ) {
            if (closed || connectionGen.value != gen) return
            reconnectAttempts = 0
            AllohaEdgeHash.wsState = AllohaEdgeHash.WS_STATE_OPEN
            analytics.log(LOG_TAG) { "ios ws open at ${elapsedSeconds()}s" }
        }

        override fun URLSession(
            session: NSURLSession,
            webSocketTask: NSURLSessionWebSocketTask,
            didCloseWithCode: NSURLSessionWebSocketCloseCode,
            reason: NSData?,
        ) {
            if (closed || connectionGen.value != gen) return
            AllohaEdgeHash.wsState = AllohaEdgeHash.WS_STATE_CLOSED
            val code = didCloseWithCode.toInt()
            analytics.log(LOG_TAG) { "ios ws closed code=$code at ${elapsedSeconds()}s" }
            if (!firstEdgeHash.isCompleted) firstEdgeHash.complete(null)
            if (code != NORMAL_CLOSURE) scheduleReconnect()
        }

        override fun URLSession(
            session: NSURLSession,
            task: NSURLSessionTask,
            didCompleteWithError: NSError?,
        ) {
            if (closed || connectionGen.value != gen) return
            if (didCompleteWithError != null) {
                AllohaEdgeHash.wsState = AllohaEdgeHash.WS_STATE_FAILED
                analytics.log(LOG_TAG) {
                    "ios ws failure at ${elapsedSeconds()}s: ${didCompleteWithError.localizedDescription}"
                }
                if (!firstEdgeHash.isCompleted) firstEdgeHash.complete(null)
                scheduleReconnect()
            }
        }
    }

    private companion object {
        const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR
        const val ACCEPT_LANGUAGE = "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7"
        const val DEFAULT_RESOLUTION = "1080"
        const val DEFAULT_AUDIO_ID = "1"
        const val PING_INTERVAL_MS = 20_000L
        const val HEARTBEAT_MS = 30_000L
        const val STATE_POLL_MS = 1_000L
        const val SEEK_JUMP_MS = 3_000L
        const val FIRST_HASH_TIMEOUT_MS = 4_000L
        const val DEFAULT_REFRESH_MS = 270_000L
        const val MIN_REFRESH_MS = 30_000L
        const val REFRESH_MARGIN_MS = 30_000L
        const val WINDOW_REFRESH_RATIO = 0.9
        const val NORMAL_CLOSURE = 1000
        const val MAX_RECONNECTS = 30
        const val MAX_RECONNECT_DELAY_MS = 15_000L
        const val HASH_LOG_CHARS = 8
        const val MESSAGE_LOG_CHARS = 120
    }
}
