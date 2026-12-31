// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
// Синхронный iOS loopback-прокси.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.source.yummyplayer.data.extractor

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.header
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.head
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import kotlin.concurrent.Volatile

internal actual fun createYummyPlayerProxy(
    httpClient: PlayerHttpClient,
    userAgentProvider: () -> String,
): YummyPlayerProxyServer = IosYummyPlayerLoopbackProxy(
    httpClient = httpClient,
    userAgentProvider = userAgentProvider,
)

/**
 * Локальный loopback-прокси на `127.0.0.1:0` (Ktor CIO) для iOS `AVPlayer`.
 * Транслирует DASH `.mpd` в HLS v7 fMP4 (`master.m3u8` + `video/{id}.m3u8` + `audio/{id}.m3u8`),
 * а `.m4s`-сегменты прозрачно скачивает как `.bmp`, снимает 54-байтный заголовок и расшифровывает AES-128-CTR.
 */
internal class IosYummyPlayerLoopbackProxy(
    private val httpClient: PlayerHttpClient,
    private val userAgentProvider: () -> String,
) : YummyPlayerProxyServer {

    private class ActiveSession(
        val data: YummyPlayerProxySession,
        val hlsBundle: YummyPlayerHlsConverter.HlsBundle,
        @Volatile var preferredBaseIndex: Int = 0,
    )

    private val sessions = LinkedHashMap<String, ActiveSession>(MAX_SESSIONS, 0.75f)
    private val downloadSemaphore = Semaphore(MAX_CONCURRENT_REQUESTS)

    @Volatile
    private var server: EmbeddedServer<*, *>? = null

    @Volatile
    private var boundPort: Int = 0

    override fun registerSession(session: YummyPlayerProxySession): Int {
        val hlsBundle = YummyPlayerHlsConverter.parseMpd(session.manifestXml)
        if (sessions.size >= MAX_SESSIONS) {
            val oldest = sessions.keys.firstOrNull()
            if (oldest != null) sessions.remove(oldest)
        }
        sessions[session.id] = ActiveSession(data = session, hlsBundle = hlsBundle)
        return ensureStarted()
    }

    override fun manifestUrl(
        port: Int,
        session: YummyPlayerProxySession,
        targetHeight: Int?,
    ): String {
        val base = "http://127.0.0.1:$port/s/${session.id}/master.m3u8"
        return if (targetHeight != null && targetHeight > 0) "$base?h=$targetHeight" else base
    }

    override fun release(): Boolean {
        val hadServer = server != null || sessions.isNotEmpty()
        sessions.clear()
        val current = server
        server = null
        boundPort = 0
        runCatching { current?.stop(gracePeriodMillis = 100L, timeoutMillis = 500L) }
        return hadServer
    }

    private fun ensureStarted(): Int {
        val existingPort = boundPort
        if (server != null && existingPort > 0) return existingPort
        val instance = embeddedServer(CIO, host = "127.0.0.1", port = 0) {
            routing {
                get("/s/{sessionId}/master.m3u8") {
                    val sessionId = call.parameters["sessionId"]
                    val active = sessionId?.let { sessions[it] }
                    if (active == null) {
                        call.respondText("Not Found", status = HttpStatusCode.NotFound)
                        return@get
                    }
                    val targetHeight = call.request.queryParameters["h"]?.toIntOrNull()
                    val playlist = active.hlsBundle.buildMasterPlaylist(targetHeight)
                    call.respondText(
                        text = playlist,
                        contentType = HLS_CONTENT_TYPE,
                        status = HttpStatusCode.OK,
                    )
                }

                get("/s/{sessionId}/video/{repId}.m3u8") {
                    serveMediaPlaylist(call, isVideo = true)
                }

                get("/s/{sessionId}/audio/{repId}.m3u8") {
                    serveMediaPlaylist(call, isVideo = false)
                }

                get("/s/{sessionId}/{path...}") {
                    serveSegment(call, headOnly = false)
                }

                head("/s/{sessionId}/{path...}") {
                    serveSegment(call, headOnly = true)
                }
            }
        }
        instance.start(wait = false)
        val port = runBlocking {
            instance.engine.resolvedConnectors().first().port
        }
        server = instance
        boundPort = port
        return port
    }

    private suspend fun serveMediaPlaylist(
        call: ApplicationCall,
        isVideo: Boolean,
    ) {
        val sessionId = call.parameters["sessionId"]
        val repId = call.parameters["repId"]
        val active = sessionId?.let { sessions[it] }
        val playlist = if (active != null && repId != null) {
            active.hlsBundle.buildMediaPlaylist(repId, isVideo = isVideo)
        } else {
            null
        }
        if (playlist == null) {
            call.respondText("Not Found", status = HttpStatusCode.NotFound)
            return
        }
        call.respondText(
            text = playlist,
            contentType = HLS_CONTENT_TYPE,
            status = HttpStatusCode.OK,
        )
    }

    private suspend fun serveSegment(
        call: ApplicationCall,
        headOnly: Boolean,
    ) {
        val sessionId = call.parameters["sessionId"]
        val active = sessionId?.let { sessions[it] }
        if (active == null) {
            call.respondText("Not Found", status = HttpStatusCode.NotFound)
            return
        }
        val relSegments = call.parameters.getAll("path").orEmpty()
        val relPath = relSegments.joinToString("/").trimStart('/')
        if (relPath.isEmpty() || containsTraversal(relPath)) {
            call.respondText("Forbidden", status = HttpStatusCode.Forbidden)
            return
        }
        val fullRelPath = if (relPath.startsWith(active.data.episodePrefix)) {
            relPath
        } else {
            active.data.episodePrefix + relPath
        }
        val bytes = fetchAndDecrypt(active, fullRelPath)
        if (bytes == null) {
            call.respondText("Bad Gateway", status = HttpStatusCode.BadGateway)
            return
        }
        val contentType = when {
            relPath.endsWith(".m4s", ignoreCase = true) -> ContentType("video", "iso.segment")
            relPath.endsWith(".mp4", ignoreCase = true) -> ContentType.Video.MP4
            else -> ContentType.Application.OctetStream
        }
        call.response.header(HttpHeaders.AcceptRanges, "bytes")
        val rangeHeader = call.request.headers[HttpHeaders.Range]
        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            val range = parseByteRange(rangeHeader, bytes.size)
            if (range == null) {
                call.response.header(HttpHeaders.ContentRange, "bytes */${bytes.size}")
                call.respondBytes(ByteArray(0), contentType, HttpStatusCode.RequestedRangeNotSatisfiable)
                return
            }
            val slice = if (headOnly) ByteArray(0) else bytes.copyOfRange(range.first, range.last + 1)
            call.response.header(HttpHeaders.ContentRange, "bytes ${range.first}-${range.last}/${bytes.size}")
            call.respondBytes(slice, contentType, HttpStatusCode.PartialContent)
            return
        }
        call.respondBytes(if (headOnly) ByteArray(0) else bytes, contentType, HttpStatusCode.OK)
    }

    private suspend fun fetchAndDecrypt(
        active: ActiveSession,
        fullRelPath: String,
    ): ByteArray? = downloadSemaphore.withPermit {
        val fetchPath = if (YummyPlayerCrypto.shouldRewriteToBmp(fullRelPath)) {
            YummyPlayerCrypto.toBmpPath(fullRelPath)
        } else {
            fullRelPath
        }
        val headers = mapOf(HttpHeaderNames.USER_AGENT to userAgentProvider())
        val bases = active.data.bases
        val startIdx = active.preferredBaseIndex.coerceIn(0, (bases.size - 1).coerceAtLeast(0))
        for (offset in bases.indices) {
            val idx = (startIdx + offset) % bases.size
            val url = "${bases[idx].trimEnd('/')}/$fetchPath"
            val response = runSuspendCatching {
                httpClient.getBytes(url = url, headers = headers)
            }.getOrNull()?.takeIf { it.isSuccess && it.bodyBytes.isNotEmpty() } ?: continue
            active.preferredBaseIndex = idx
            val stripped = YummyPlayerCrypto.stripBmpHeader(response.bodyBytes)
            return@withPermit if (YummyPlayerCrypto.isEncryptedPath(fullRelPath)) {
                runCatching { YummyPlayerCrypto.decryptSegment(stripped, active.data.aesKey) }.getOrNull()
            } else {
                stripped
            }
        }
        null
    }

    private fun containsTraversal(path: String): Boolean =
        path.contains("..") || path.contains('\\') || path.contains("%2e", ignoreCase = true)

    private fun parseByteRange(
        header: String,
        totalLength: Int,
    ): IntRange? {
        if (totalLength <= 0) return null
        val spec = header.removePrefix("bytes=").substringBefore(',').trim()
        val dash = spec.indexOf('-')
        if (dash < 0) return null
        val startStr = spec.substring(0, dash).trim()
        val endStr = spec.substring(dash + 1).trim()
        val start: Int
        val end: Int
        if (startStr.isEmpty()) {
            val suffix = endStr.toIntOrNull()?.takeIf { it > 0 } ?: return null
            start = (totalLength - suffix).coerceAtLeast(0)
            end = totalLength - 1
        } else {
            start = startStr.toIntOrNull()?.takeIf { it in 0 until totalLength } ?: return null
            end =
                if (endStr.isEmpty()) {
                    totalLength - 1
                } else {
                    (endStr.toIntOrNull() ?: return null).coerceAtMost(totalLength - 1)
                }
        }
        return if (start <= end) start..end else null
    }

    private companion object {
        const val MAX_SESSIONS = 4
        const val MAX_CONCURRENT_REQUESTS = 8
        val HLS_CONTENT_TYPE = ContentType("application", "vnd.apple.mpegurl")
    }
}
