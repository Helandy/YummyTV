@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.feature.player.ui.mobile.engine

import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.posix.AF_INET
import platform.posix.O_RDONLY
import platform.posix.SHUT_RDWR
import platform.posix.SOCK_STREAM
import platform.posix.SOL_SOCKET
import platform.posix.SO_NOSIGPIPE
import platform.posix.SO_REUSEADDR
import platform.posix.S_IFMT
import platform.posix.S_IFREG
import platform.posix.accept
import platform.posix.bind
import platform.posix.close
import platform.posix.getsockname
import platform.posix.listen
import platform.posix.open
import platform.posix.pread
import platform.posix.recv
import platform.posix.send
import platform.posix.setsockopt
import platform.posix.shutdown
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import platform.posix.socket
import platform.posix.socklen_tVar
import platform.posix.stat
import kotlin.concurrent.AtomicInt

/**
 * Минимальный локальный HTTP/1.1-сервер на `127.0.0.1:0` для офлайн-воспроизведения
 * скачанных HLS-плейлистов (`.m3u8` + `.ts`/`.m4s`/ключи) в `AVPlayer` на iOS.
 *
 * `AVAssetResourceLoaderDelegate` с кастомной схемой не поддерживается `AVFoundation` для
 * загрузки медиа-сегментов HLS, поэтому локальные сегменты отдаются через loopback HTTP.
 */
internal class IosLocalHlsHttpServer(private val baseDir: String) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val serverFdRef = AtomicInt(-1)
    private val stopped = AtomicInt(0)

    var port: Int = 0
        private set

    fun start(): Int {
        if (port > 0) return port
        val fd = socket(AF_INET, SOCK_STREAM, 0)
        if (fd < 0) error("Failed to create loopback socket")

        try {
            memScoped {
                val one = alloc<IntVar>().apply { value = 1 }
                setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, one.ptr, sizeOf<IntVar>().convert())
                setsockopt(fd, SOL_SOCKET, SO_NOSIGPIPE, one.ptr, sizeOf<IntVar>().convert())

                val addr = alloc<sockaddr_in>()
                addr.sin_len = sizeOf<sockaddr_in>().convert()
                addr.sin_family = AF_INET.convert()
                addr.sin_port = 0u
                addr.sin_addr.s_addr = LOOPBACK_IPV4_NET_ORDER

                if (bind(fd, addr.ptr.reinterpret<sockaddr>(), sizeOf<sockaddr_in>().convert()) != 0) {
                    error("Failed to bind loopback HTTP server")
                }
                if (listen(fd, LISTEN_BACKLOG) != 0) {
                    error("Failed to listen on loopback HTTP server")
                }

                val bound = alloc<sockaddr_in>()
                val len = alloc<socklen_tVar>().apply { value = sizeOf<sockaddr_in>().convert() }
                if (getsockname(fd, bound.ptr.reinterpret<sockaddr>(), len.ptr) != 0) {
                    error("Failed to resolve bound loopback port")
                }
                val netPort = bound.sin_port.toInt() and 0xFFFF
                port = ((netPort and 0xFF) shl 8) or ((netPort ushr 8) and 0xFF)
            }
        } catch (t: Throwable) {
            close(fd)
            throw t
        }

        serverFdRef.value = fd
        scope.launch { acceptLoop(fd) }
        return port
    }

    fun urlFor(fileName: String): String {
        val clean = fileName.trimStart('/')
        return "http://$LOOPBACK_HOST:$port/$clean"
    }

    fun stop() {
        if (!stopped.compareAndSet(0, 1)) return
        val fd = serverFdRef.getAndSet(-1)
        if (fd >= 0) {
            shutdown(fd, SHUT_RDWR)
            close(fd)
        }
        scope.cancel()
    }

    private fun acceptLoop(serverFd: Int) {
        while (stopped.value == 0 && scope.isActive) {
            val clientFd = accept(serverFd, null, null)
            if (clientFd < 0) {
                if (stopped.value != 0) break
            } else {
                memScoped {
                    val one = alloc<IntVar>().apply { value = 1 }
                    setsockopt(clientFd, SOL_SOCKET, SO_NOSIGPIPE, one.ptr, sizeOf<IntVar>().convert())
                }
                scope.launch {
                    try {
                        handleClient(clientFd)
                    } finally {
                        close(clientFd)
                    }
                }
            }
        }
    }

    private fun handleClient(clientFd: Int) {
        val requestText = readHttpHeaders(clientFd) ?: return
        val lines = requestText.split("\r\n")
        val requestLine = lines.firstOrNull()?.trim().orEmpty()
        val parts = requestLine.split(' ')
        if (parts.size < 2) {
            sendStatus(clientFd, 400, "Bad Request")
            return
        }

        val method = parts[0].uppercase()
        if (method != "GET" && method != "HEAD") {
            sendStatus(clientFd, 405, "Method Not Allowed")
            return
        }

        val rawTarget = parts[1].substringBefore('?')
        val relativePath = decodeUrlPath(rawTarget)?.trimStart('/')
        if (relativePath.isNullOrBlank() || relativePath.contains("..") || relativePath.contains('\u0000')) {
            sendStatus(clientFd, 400, "Bad Request")
            return
        }

        val fullPath = "$baseDir/$relativePath"
        val fileSize = regularFileSize(fullPath)
        if (fileSize == null) {
            sendStatus(clientFd, 404, "Not Found")
            return
        }

        val rangeHeader = lines.drop(1)
            .firstOrNull { it.startsWith("Range:", ignoreCase = true) }
            ?.substringAfter(':')
            ?.trim()

        val contentType = contentTypeFor(relativePath)
        val range = if (rangeHeader != null) {
            parseByteRange(rangeHeader, fileSize)
                ?: run {
                    sendStatus(
                        clientFd = clientFd,
                        code = 416,
                        reason = "Range Not Satisfiable",
                        extraHeaders = "Content-Range: bytes */$fileSize\r\n",
                    )
                    return
                }
        } else {
            null
        }

        val start: Long
        val end: Long
        val headerBlock: String
        if (range != null) {
            start = range.first
            end = range.second
            val length = end - start + 1L
            headerBlock = buildString {
                append("HTTP/1.1 206 Partial Content\r\n")
                append("Content-Type: ").append(contentType).append("\r\n")
                append("Content-Length: ").append(length).append("\r\n")
                append(
                    "Content-Range: bytes ",
                ).append(start).append('-').append(end).append('/').append(fileSize).append("\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Connection: close\r\n\r\n")
            }
        } else {
            start = 0L
            end = (fileSize - 1L).coerceAtLeast(-1L)
            headerBlock = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: ").append(contentType).append("\r\n")
                append("Content-Length: ").append(fileSize).append("\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Connection: close\r\n\r\n")
            }
        }

        if (!sendAll(clientFd, headerBlock.encodeToByteArray())) return
        if (method == "HEAD" || fileSize == 0L || end < start) return

        streamFileRange(clientFd, fullPath, start, end - start + 1L)
    }

    private fun readHttpHeaders(clientFd: Int): String? {
        val acc = ByteArray(MAX_HEADER_BYTES)
        var total = 0
        val chunk = ByteArray(1024)
        var headerComplete = false
        while (total < MAX_HEADER_BYTES && !headerComplete) {
            val n = chunk.usePinned { pinned ->
                recv(clientFd, pinned.addressOf(0), chunk.size.convert(), 0).toInt()
            }
            if (n <= 0) break
            val copyLen = n.coerceAtMost(MAX_HEADER_BYTES - total)
            chunk.copyInto(acc, destinationOffset = total, startIndex = 0, endIndex = copyLen)
            total += copyLen
            headerComplete = containsHeaderTerminator(acc, total)
        }
        if (total <= 0) return null
        return acc.decodeToString(startIndex = 0, endIndex = total)
    }

    private fun containsHeaderTerminator(
        buf: ByteArray,
        len: Int,
    ): Boolean {
        if (len < 4) return false
        for (i in 0..len - 4) {
            val isFirstCrlf = buf[i] == '\r'.code.toByte() && buf[i + 1] == '\n'.code.toByte()
            val isSecondCrlf = buf[i + 2] == '\r'.code.toByte() && buf[i + 3] == '\n'.code.toByte()
            if (isFirstCrlf && isSecondCrlf) {
                return true
            }
        }
        return false
    }

    private fun regularFileSize(path: String): Long? = memScoped {
        val st = alloc<stat>()
        if (stat(path, st.ptr) != 0) return null
        if ((st.st_mode.toInt() and S_IFMT) != S_IFREG) return null
        st.st_size
    }

    private fun streamFileRange(
        clientFd: Int,
        path: String,
        startOffset: Long,
        byteCount: Long,
    ) {
        val fileFd = open(path, O_RDONLY)
        if (fileFd < 0) return
        try {
            val buffer = ByteArray(STREAM_BUFFER_SIZE)
            var offset = startOffset
            var remaining = byteCount
            while (remaining > 0L && stopped.value == 0) {
                val toRead = remaining.coerceAtMost(buffer.size.toLong()).toInt()
                val read = buffer.usePinned { pinned ->
                    pread(fileFd, pinned.addressOf(0), toRead.convert(), offset).toInt()
                }
                if (read <= 0 || !sendAll(clientFd, buffer, read)) break
                offset += read
                remaining -= read
            }
        } finally {
            close(fileFd)
        }
    }

    private fun sendStatus(
        clientFd: Int,
        code: Int,
        reason: String,
        extraHeaders: String = "",
    ) {
        val response = buildString {
            append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
            append(extraHeaders)
            append("Content-Length: 0\r\n")
            append("Connection: close\r\n\r\n")
        }
        sendAll(clientFd, response.encodeToByteArray())
    }

    private fun sendAll(
        clientFd: Int,
        data: ByteArray,
        length: Int = data.size,
    ): Boolean {
        var sentTotal = 0
        return data.usePinned { pinned ->
            while (sentTotal < length) {
                val sent = send(
                    clientFd,
                    pinned.addressOf(sentTotal),
                    (length - sentTotal).convert(),
                    0,
                ).toInt()
                if (sent <= 0) return@usePinned false
                sentTotal += sent
            }
            true
        }
    }

    private fun parseByteRange(
        header: String,
        fileSize: Long,
    ): Pair<Long, Long>? {
        if (fileSize <= 0L || !header.startsWith("bytes=", ignoreCase = true)) return null
        val spec = header.substring(6).substringBefore(',').trim()
        val dash = spec.indexOf('-')
        if (dash < 0) return null
        val startPart = spec.substring(0, dash).trim()
        val endPart = spec.substring(dash + 1).trim()
        return if (startPart.isEmpty()) {
            endPart.toLongOrNull()
                ?.takeIf { it > 0L }
                ?.let { suffix -> (fileSize - suffix).coerceAtLeast(0L) to (fileSize - 1L) }
        } else {
            val start = startPart.toLongOrNull()?.takeIf { it in 0L until fileSize } ?: return null
            val end = if (endPart.isEmpty()) {
                fileSize - 1L
            } else {
                endPart.toLongOrNull()?.coerceAtMost(fileSize - 1L)
            }
            if (end != null && end >= start) start to end else null
        }
    }

    private fun decodeUrlPath(raw: String): String? {
        val out = ByteArray(raw.length)
        var outLen = 0
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '%') {
                val decodedByte = decodePercentByte(raw, i) ?: return null
                out[outLen++] = decodedByte
                i += 3
            } else {
                val encoded = ch.toString().encodeToByteArray()
                if (outLen + encoded.size > out.size) return raw
                encoded.copyInto(out, outLen)
                outLen += encoded.size
                i++
            }
        }
        return out.decodeToString(0, outLen)
    }

    private fun decodePercentByte(
        raw: String,
        index: Int,
    ): Byte? {
        if (index + 2 >= raw.length) return null
        val hi = raw[index + 1].digitToIntOrNull(16) ?: return null
        val lo = raw[index + 2].digitToIntOrNull(16) ?: return null
        return ((hi shl 4) or lo).toByte()
    }

    private fun contentTypeFor(relativePath: String): String =
        when (relativePath.substringAfterLast('.', "").lowercase()) {
            "m3u8" -> "application/vnd.apple.mpegurl"
            "ts" -> "video/mp2t"
            "mp4", "m4s" -> "video/mp4"
            "aac" -> "audio/aac"
            "mp3" -> "audio/mpeg"
            "vtt", "webvtt" -> "text/vtt"
            else -> "application/octet-stream"
        }

    private companion object {
        const val LOOPBACK_HOST = "127.0.0.1"
        const val LOOPBACK_IPV4_NET_ORDER = 0x0100007Fu
        const val LISTEN_BACKLOG = 16
        const val MAX_HEADER_BYTES = 16 * 1024
        const val STREAM_BUFFER_SIZE = 64 * 1024
    }
}
