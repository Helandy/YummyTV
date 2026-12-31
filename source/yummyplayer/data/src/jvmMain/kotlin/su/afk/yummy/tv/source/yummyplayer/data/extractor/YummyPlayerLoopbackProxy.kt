// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.utils.network.HttpHeaderNames
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Локальный HTTP/1.1 loopback-прокси (`127.0.0.1`) для YummyPlayer.
 *
 * Зачем нужен: CDN YummyPlayer отдаёт манифест и зашифрованные сегменты под расширением `.bmp`
 * с 54-байтным BMP-заголовком и шифрованием AES-128-CTR поверх `/enc/...`.
 * Прокси прозрачно снимает BMP-заголовок, расшифровывает сегменты, перебирает зеркала [Session.bases]
 * и позволяет Media3 / mpv воспроизводить стандартный MPEG-DASH без правок в слое проигрывателя.
 *
 * Гарантии стабильности:
 * - Привязывается строго к IPv4 `127.0.0.1` (`InetAddress.getLoopbackAddress()` на Android даёт `[::1]`).
 * - Все активные клиентские сокеты отслеживаются и принудительно закрываются при [release].
 * - Сетевые обрывы клиента (перемотка, смена качества, закрытие плеера) ловятся и не валят процесс.
 * - Параллельные загрузки сегментов ограничены семафором ([MAX_CONCURRENT_REQUESTS]).
 */
internal class YummyPlayerLoopbackProxy(
    private val httpClient: PlayerHttpClient,
    private val userAgentProvider: () -> String,
) : AutoCloseable {

    internal class Session(
        val id: String,
        val manifestRelPath: String,
        val episodePrefix: String,
        val manifestXml: String,
        val bases: List<String>,
        val aesKey: ByteArray,
    ) {
        val preferredBaseIndex = AtomicInteger(0)
    }

    private val lock = Any()
    private val sessions = object : LinkedHashMap<String, Session>(MAX_SESSIONS, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Session>): Boolean = size > MAX_SESSIONS
    }
    private val activeClients: MutableSet<Socket> =
        Collections.newSetFromMap(ConcurrentHashMap())
    private val fetchLimiter = Semaphore(MAX_CONCURRENT_REQUESTS)

    private var serverSocket: ServerSocket? = null
    private var scope: CoroutineScope? = null

    val isRunning: Boolean
        get() = synchronized(lock) { serverSocket?.isClosed == false }

    val sessionCount: Int
        get() = synchronized(lock) { sessions.size }

    val activeClientCount: Int
        get() = activeClients.size

    /** Регистрирует сессию и при необходимости запускает локальный сервер. Возвращает порт. */
    fun registerSession(session: Session): Int = synchronized(lock) {
        sessions[session.id] = session
        ensureStartedLocked()
    }

    /** Останавливает сервер, закрывает все активные клиентские сокеты и очищает сессии. */
    fun release(): Boolean {
        val socketToClose: ServerSocket?
        val scopeToCancel: CoroutineScope?
        synchronized(lock) {
            socketToClose = serverSocket
            scopeToCancel = scope
            serverSocket = null
            scope = null
            sessions.clear()
        }
        scopeToCancel?.cancel()
        runCatching { socketToClose?.close() }
        // Закрываем все блокирующие клиентские сокеты, чтобы in-flight чтения не висели до soTimeout.
        val clientsSnapshot = activeClients.toList()
        clientsSnapshot.forEach { client ->
            runCatching { client.close() }
            activeClients.remove(client)
        }
        return socketToClose != null
    }

    override fun close() {
        release()
    }

    private fun ensureStartedLocked(): Int {
        serverSocket?.takeIf { !it.isClosed }?.let { return it.localPort }

        val loopbackIpv4 = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val socket = ServerSocket(0, SERVER_BACKLOG, loopbackIpv4).apply {
            reuseAddress = true
        }
        val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
        val proxyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
        serverSocket = socket
        scope = proxyScope

        proxyScope.launch {
            acceptLoop(socket, proxyScope)
        }
        return socket.localPort
    }

    private suspend fun acceptLoop(
        socket: ServerSocket,
        proxyScope: CoroutineScope,
    ) {
        while (proxyScope.isActive && !socket.isClosed) {
            when (val accepted = acceptClient(socket)) {
                AcceptResult.Stop -> break
                AcceptResult.Retry -> Unit
                is AcceptResult.Connected -> launchClientHandler(accepted.socket, proxyScope)
            }
        }
    }

    private fun launchClientHandler(
        client: Socket,
        proxyScope: CoroutineScope,
    ) {
        activeClients.add(client)
        proxyScope.launch {
            try {
                handleClient(client)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: IOException) {
                // Клиент закрыл соединение раньше времени (перемотка, смена качества, выход из плеера).
            } catch (_: Exception) {
                // Защита от необработанных исключений в фоновом обработчике сокета.
            } finally {
                activeClients.remove(client)
                runCatching { client.close() }
            }
        }
    }

    private fun acceptClient(socket: ServerSocket): AcceptResult = try {
        AcceptResult.Connected(socket.accept())
    } catch (_: SocketException) {
        AcceptResult.Stop
    } catch (_: IOException) {
        if (socket.isClosed) AcceptResult.Stop else AcceptResult.Retry
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        if (socket.isClosed) AcceptResult.Stop else AcceptResult.Retry
    }

    private sealed interface AcceptResult {
        data class Connected(val socket: Socket) : AcceptResult
        data object Retry : AcceptResult
        data object Stop : AcceptResult
    }

    private suspend fun handleClient(client: Socket) {
        client.soTimeout = CLIENT_TIMEOUT_MS
        val input = BufferedInputStream(client.getInputStream())
        val output = BufferedOutputStream(client.getOutputStream())

        val request = readHttpRequest(input, output) ?: return
        serveRequest(request, output)
    }

    private fun readHttpRequest(
        input: BufferedInputStream,
        output: BufferedOutputStream,
    ): ParsedHttpRequest? {
        val requestLine = readAsciiLine(input) ?: return null
        val parts = requestLine.split(' ')
        if (parts.size < 2) {
            writeError(output, 400, "Bad Request")
            return null
        }
        val headers = HashMap<String, String>()
        var headerCount = 0
        while (headerCount < MAX_HEADERS) {
            val line = readAsciiLine(input)
            if (line.isNullOrEmpty()) break
            headerCount++
            val colon = line.indexOf(':')
            if (colon > 0) {
                headers[line.substring(0, colon).trim().lowercase()] =
                    line.substring(colon + 1).trim()
            }
        }
        val method = parts[0].uppercase()
        if (method != "GET" && method != "HEAD") {
            writeError(output, 405, "Method Not Allowed")
            return null
        }
        return ParsedHttpRequest(method = method, rawTarget = parts[1], headers = headers)
    }

    private suspend fun serveRequest(
        request: ParsedHttpRequest,
        output: BufferedOutputStream,
    ) {
        val (rawPath, query) = splitPathAndQuery(request.rawTarget)
        val parsed = parseSessionPath(rawPath)
        val session = parsed?.let { (sessionId, _) -> synchronized(lock) { sessions[sessionId] } }
        if (parsed == null || session == null) {
            writeError(output, 404, "Not Found")
            return
        }

        val relPath = parsed.second
        val headOnly = request.method == "HEAD"
        if (relPath == session.manifestRelPath) {
            val height = parseQueryParam(query, "h")?.toIntOrNull()
            val mpdBytes = YummyPlayerMpdUtils.filterVideoByHeight(session.manifestXml, height)
                .toByteArray(Charsets.UTF_8)
            writePayload(
                output = output,
                bytes = mpdBytes,
                contentType = "application/dash+xml",
                rangeHeader = request.headers["range"],
                headOnly = headOnly,
            )
            return
        }

        if (!relPath.startsWith(session.episodePrefix)) {
            writeError(output, 403, "Forbidden")
            return
        }

        val data = fetchLimiter.withPermit {
            fetchAndDecodeResource(session, relPath)
        }
        if (data == null) {
            writeError(output, 502, "Bad Gateway")
        } else {
            writePayload(
                output = output,
                bytes = data,
                contentType = contentTypeForPath(relPath),
                rangeHeader = request.headers["range"],
                headOnly = headOnly,
            )
        }
    }

    private data class ParsedHttpRequest(
        val method: String,
        val rawTarget: String,
        val headers: Map<String, String>,
    )

    private suspend fun fetchAndDecodeResource(
        session: Session,
        relPath: String,
    ): ByteArray? {
        val fetchPath = if (YummyPlayerCrypto.shouldRewriteToBmp(relPath)) {
            YummyPlayerCrypto.toBmpPath(relPath)
        } else {
            relPath
        }
        val baseCount = session.bases.size
        if (baseCount == 0) return null

        val startIdx = session.preferredBaseIndex.get().coerceIn(0, baseCount - 1)
        val headers = mapOf(HttpHeaderNames.USER_AGENT to userAgentProvider())

        for (offset in 0 until baseCount) {
            val idx = (startIdx + offset) % baseCount
            val targetUrl = "${session.bases[idx].trimEnd('/')}/$fetchPath"
            val decoded = fetchAndDecodeFromUrl(targetUrl, relPath, session.aesKey, headers)
            if (decoded != null) {
                session.preferredBaseIndex.set(idx)
                return decoded
            }
        }
        return null
    }

    private suspend fun fetchAndDecodeFromUrl(
        targetUrl: String,
        relPath: String,
        aesKey: ByteArray,
        headers: Map<String, String>,
    ): ByteArray? {
        val response = runSuspendCatching {
            httpClient.getBytes(url = targetUrl, headers = headers)
        }.getOrNull() ?: return null
        if (!response.isSuccess || response.bodyBytes.isEmpty()) return null
        return runCatching {
            val unboxed = YummyPlayerCrypto.stripBmpHeader(response.bodyBytes)
            if (YummyPlayerCrypto.isEncryptedPath(relPath)) {
                YummyPlayerCrypto.decryptSegment(unboxed, aesKey)
            } else {
                unboxed
            }
        }.getOrNull()
    }

    private fun writePayload(
        output: BufferedOutputStream,
        bytes: ByteArray,
        contentType: String,
        rangeHeader: String?,
        headOnly: Boolean,
    ) {
        val range = parseByteRange(rangeHeader, bytes.size)
        if (rangeHeader != null && range == null) {
            val header = buildString {
                append("HTTP/1.1 416 Range Not Satisfiable\r\n")
                append("Content-Range: bytes */${bytes.size}\r\n")
                append("Content-Length: 0\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(header.toByteArray(Charsets.US_ASCII))
            output.flush()
            return
        }

        if (range != null) {
            val (start, endInclusive) = range
            val length = endInclusive - start + 1
            val header = buildString {
                append("HTTP/1.1 206 Partial Content\r\n")
                append("Content-Type: $contentType\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Content-Range: bytes $start-$endInclusive/${bytes.size}\r\n")
                append("Content-Length: $length\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(header.toByteArray(Charsets.US_ASCII))
            if (!headOnly) {
                output.write(bytes, start, length)
            }
            output.flush()
            return
        }

        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $contentType\r\n")
            append("Accept-Ranges: bytes\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.US_ASCII))
        if (!headOnly) {
            output.write(bytes)
        }
        output.flush()
    }

    private fun writeError(
        output: BufferedOutputStream,
        code: Int,
        reason: String,
    ) {
        val header = "HTTP/1.1 $code $reason\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        output.write(header.toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    private fun readAsciiLine(input: BufferedInputStream): String? {
        val buffer = ByteArrayOutputStream(128)
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (buffer.size() == 0) null else buffer.toString(Charsets.US_ASCII.name())
            }
            if (b == '\n'.code) {
                val bytes = buffer.toByteArray()
                val len = if (bytes.isNotEmpty() && bytes.last() == '\r'.code.toByte()) {
                    bytes.size - 1
                } else {
                    bytes.size
                }
                return String(bytes, 0, len, Charsets.US_ASCII)
            }
            if (buffer.size() < MAX_HEADER_LINE_BYTES) {
                buffer.write(b)
            }
        }
    }

    private fun splitPathAndQuery(target: String): Pair<String, String> {
        val qIdx = target.indexOf('?')
        return if (qIdx >= 0) {
            target.substring(0, qIdx) to target.substring(qIdx + 1)
        } else {
            target to ""
        }
    }

    private fun parseSessionPath(rawPath: String): Pair<String, String>? {
        if (!rawPath.startsWith("/s/")) return null
        val rest = rawPath.removePrefix("/s/")
        val slash = rest.indexOf('/')
        if (slash <= 0 || slash >= rest.length - 1) return null
        val sessionId = rest.substring(0, slash)
        val relPath = rest.substring(slash + 1)
        val lowered = relPath.lowercase()
        val hasTraversal = relPath.contains("..") || lowered.contains("%2e") || relPath.contains('\\')
        if (hasTraversal || relPath.startsWith("/") || relPath.any { it.code < 0x20 }) {
            return null
        }
        return sessionId to relPath
    }

    private fun parseQueryParam(
        query: String,
        name: String,
    ): String? {
        if (query.isBlank()) return null
        return query.split('&')
            .mapNotNull { part ->
                val eq = part.indexOf('=')
                if (eq > 0 && part.substring(0, eq) == name) part.substring(eq + 1) else null
            }
            .firstOrNull()
    }

    private fun parseByteRange(
        rangeHeader: String?,
        totalLength: Int,
    ): Pair<Int, Int>? {
        if (rangeHeader == null || totalLength <= 0) return null
        val match = BYTE_RANGE_REGEX.matchEntire(rangeHeader.trim()) ?: return null
        val startStr = match.groupValues[1]
        val endStr = match.groupValues[2]
        val start: Int
        val end: Int
        if (startStr.isEmpty()) {
            val suffix = endStr.toIntOrNull() ?: return null
            if (suffix <= 0) return null
            start = (totalLength - suffix).coerceAtLeast(0)
            end = totalLength - 1
        } else {
            start = startStr.toIntOrNull() ?: return null
            end = if (endStr.isEmpty()) totalLength - 1 else (endStr.toIntOrNull() ?: return null)
        }
        if (start < 0 || start >= totalLength || end < start) return null
        return start to end.coerceAtMost(totalLength - 1)
    }

    private fun contentTypeForPath(path: String): String = when {
        path.endsWith(".mpd", ignoreCase = true) -> "application/dash+xml"
        path.endsWith(".m4s", ignoreCase = true) -> "video/mp4"
        path.endsWith(".ass", ignoreCase = true) -> "text/plain; charset=utf-8"
        else -> "application/octet-stream"
    }

    private companion object {
        const val MAX_SESSIONS = 4
        const val MAX_CONCURRENT_REQUESTS = 8
        const val MAX_HEADERS = 64
        const val SERVER_BACKLOG = 32
        const val CLIENT_TIMEOUT_MS = 30_000
        const val MAX_HEADER_LINE_BYTES = 8 * 1024
        val BYTE_RANGE_REGEX = Regex("""^bytes=(\d*)-(\d*)$""", RegexOption.IGNORE_CASE)
    }
}
