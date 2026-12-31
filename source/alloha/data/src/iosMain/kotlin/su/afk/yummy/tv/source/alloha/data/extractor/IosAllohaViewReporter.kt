// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.alloha.data.extractor

import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import platform.Foundation.NSUUID
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

internal data class IosAllohaPlayedStream(
    val manifestUrl: String,
    val audioLabel: String,
    val qualityHeight: Int,
)

/**
 * Нативная iOS-реализация телеметрии просмотра Alloha (`POST /events` + `POST /stat`),
 * повторяющая поведение JVM `AllohaViewReporter` поверх Ktor [PlayerHttpClient].
 */
internal class IosAllohaViewReporter(
    private val httpClient: PlayerHttpClient,
    private val ticket: AllohaViewTicket,
    private val iframeUrl: String,
    private val origin: String,
    private val userAgent: String,
    private val profile: AllohaClientProfile,
    private val stream: IosAllohaPlayedStream,
    private val positionMs: () -> Long,
    private val durationMs: () -> Long,
    private val analytics: AnalyticsTracker,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val eventsMutex = Mutex()
    private val events = mutableListOf<JsonObject>()
    private val clientSessionId = NSUUID().UUIDString.replace("-", "").lowercase()
    private val clientRequestId = NSUUID().UUIDString.replace("-", "").lowercase()
    private val playerInitAt = currentEpochMillis()
    private val sentPercents = mutableSetOf<Int>()
    private var lastPosition = positionMs()
    private var played = 0.0
    private var lastReportedPlayed = 0.0
    private var lastReportedBytes = 0L
    private var restricted = false
    private var sentEvents = 0
    private var sentStats = 0

    fun start() {
        scope.launch {
            emitStartup()
            flush()
            postStat(percent = null)
            postStat(percent = 0)
            var tick = 0
            while (isActive && !restricted) {
                delay(HEARTBEAT_MS)
                tick++
                sample()
                emitPercentMilestones()
                if (tick % FLUSH_EVERY_TICKS == 0) flush()
            }
        }
    }

    fun close() {
        scope.launch {
            sample()
            emit("pause", paused = true)
            emit("view_finish", "watchTimeSec" to played.toLong(), "completed" to false)
            flush()
            scope.cancel()
        }
        analytics.log(LOG_TAG) { "ios view reporter closing events=$sentEvents stats=$sentStats" }
    }

    private suspend fun emitStartup() {
        val sinceInit = currentEpochMillis() - playerInitAt
        emit("ad_block_start", paused = true)
        emit(
            "view_start",
            "fileChangeType" to "initial",
            "autoplay" to false,
            "resumeFrom" to positionMs() / 1_000.0,
            "startupQuality" to stream.qualityHeight,
            "startupAudio" to stream.audioLabel,
            paused = true,
        )
        emit(
            "startup",
            "fileChangeType" to "initial",
            "playerStartupMs" to sinceInit,
            paused = true,
        )
        emit("play", paused = true)
        emit("pause", paused = true)
        emit("playback_ready", "timeToPlaybackReadyMs" to sinceInit, paused = true)
        emit("ad_block_end", "adDurationMs" to 0, "adDurationCumulativeMs" to 0, paused = true)
        emit("play", "pauseDurationMs" to 0)
        emit(
            "first_frame",
            "timeToFirstFrameMs" to sinceInit,
            "adDurationMs" to 0,
            "viewStartSource" to "playing",
        )
        emit(
            "file_load_complete",
            "fileChangeType" to "initial",
            "viewStartSource" to "playing",
            "totalFileChangeMs" to sinceInit,
            "adDurationMs" to 0,
            "autoplay" to false,
        )
    }

    private suspend fun sample() {
        val position = positionMs()
        val delta = (position - lastPosition) / 1_000.0
        if (delta > 0 && delta < MAX_STEP_SECONDS) played += delta
        lastPosition = position
        val bytes = AllohaEdgeHash.bytesLoaded.get()
        emit(
            "heartbeat",
            "bytesLoadedTotal" to bytes,
            "bytesLoadedDelta" to (bytes - lastReportedBytes).coerceAtLeast(0L),
            "playedSecondsDelta" to ((played - lastReportedPlayed) * 1_000).toLong() / 1_000.0,
            "isBuffering" to false,
            "isSeeking" to false,
            "playbackRate" to 1,
        )
        lastReportedPlayed = played
        lastReportedBytes = bytes
    }

    private suspend fun emitPercentMilestones() {
        val duration = durationMs()
        if (duration <= 0) return
        val percent = (positionMs() * 100 / duration).toInt()
        for (milestone in PERCENTS) {
            if (percent >= milestone && sentPercents.add(milestone)) {
                emit("view_percent", "percent" to milestone, "watchTimeSec" to played.toLong())
                postStat(percent = milestone)
            }
        }
    }

    private suspend fun emit(
        type: String,
        vararg extra: Pair<String, Any?>,
        paused: Boolean = false,
    ) {
        val now = currentEpochMillis()
        val duration = durationMs()
        val event = buildJsonObject {
            put("url", JsonNull)
            put("manifestUrl", stream.manifestUrl)
            put("currentTime", positionMs() / 1_000.0)
            if (duration > 0) put("duration", duration / 1_000.0) else put("duration", JsonNull)
            put("bufferLength", JsonNull)
            put("paused", paused)
            put("audioTrack", stream.audioLabel)
            put("quality", stream.qualityHeight)
            put("subtitle", JsonNull)
            put("event_type", type)
            put("at", now)
            put("since", now - playerInitAt)
            for ((key, value) in extra) {
                when (value) {
                    null -> put(key, JsonNull)
                    is Boolean -> put(key, JsonPrimitive(value))
                    is Number -> put(key, JsonPrimitive(value))
                    is String -> put(key, JsonPrimitive(value))
                    else -> put(key, JsonPrimitive(value.toString()))
                }
            }
        }
        eventsMutex.withLock { events += event }
    }

    private suspend fun flush() {
        if (restricted) return
        val snapshot = eventsMutex.withLock {
            if (events.isEmpty()) return
            events.toList().also { events.clear() }
        }
        val payload = buildJsonObject {
            put("token", ticket.token)
            put("domain", ticket.domain)
            put("loadId", ticket.loadId.orEmpty())
            put("isTrailer", false)
            put("dropped", 0)
            put("playerInitAt", playerInitAt)
            put("clientSessionId", clientSessionId)
            put("clientRequestId", clientRequestId)
            put("env", environment())
            put("events", JsonArray(snapshot))
        }.toString()
        val formBody = "token=${ticket.token.encodeURLParameter()}&payload=${payload.encodeURLParameter()}"
        post("/events", formBody)
        sentEvents++
    }

    private suspend fun postStat(percent: Int?) {
        val params = buildList {
            add("id" to ticket.fileId)
            add("token" to ticket.token)
            add("domain" to ticket.domain)
            add("url" to iframeUrl)
            add("type" to "mgpo")
            add("ab" to "false")
            percent?.let { add("percent" to it.toString()) }
            add("info[wasm]" to "true")
            add("info[sw]" to "false")
            add("info[resolution][screenWidth]" to profile.screenWidth.toString())
            add("info[resolution][screenHeight]" to profile.screenHeight.toString())
            add("info[resolution][windowWidth]" to profile.windowWidth.toString())
            add("info[resolution][windowHeight]" to profile.windowHeight.toString())
            add("info[resolution][devicePixelRatio]" to jsNumber(profile.pixelRatio))
            add("info[webSocket]" to "true")
            add("info[platform]" to profile.platform)
        }
        val formBody = params.joinToString("&") { (k, v) ->
            "${k.encodeURLParameter()}=${v.encodeURLParameter()}"
        }
        sentStats++
        post("/stat", formBody)
    }

    private suspend fun post(
        path: String,
        formBody: String,
    ) {
        if (restricted) return
        try {
            val response = httpClient.postText(
                url = origin + path,
                body = formBody,
                headers = mapOf(
                    HttpHeaderNames.USER_AGENT to userAgent,
                    "Origin" to origin,
                    "Referer" to iframeUrl,
                    "Accept-Language" to ACCEPT_LANGUAGE,
                    "Content-Type" to "application/x-www-form-urlencoded",
                ),
            )
            val code = response.statusCode
            if (path == "/events") AllohaEdgeHash.reporterEventsHttp = code
            if (path == "/stat") AllohaEdgeHash.reporterStatHttp = code
            analytics.log(LOG_TAG) { "ios view report $path http=$code" }
            if (code == 403 || code == 429) {
                restricted = true
                AllohaEdgeHash.reporterRestricted = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            analytics.log(LOG_TAG) { "ios view report $path failed ${error::class.simpleName}" }
        }
    }

    private fun environment(): JsonObject = buildJsonObject {
        put("connectionType", "4g")
        put("downlink", DOWNLINK_MBPS)
        put("pixelRatio", profile.pixelRatio)
        put("screenW", profile.screenWidth)
        put("screenH", profile.screenHeight)
    }

    private companion object {
        const val LOG_TAG = PersistedLogTags.ALLOHA_EXTRACTOR
        const val ACCEPT_LANGUAGE = "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7"
        const val HEARTBEAT_MS = 10_000L
        const val FLUSH_EVERY_TICKS = 3
        const val MAX_STEP_SECONDS = 2.0 * 10
        const val DOWNLINK_MBPS = 1.55
        val PERCENTS = listOf(10, 30, 60, 97)
    }
}
