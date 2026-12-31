@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import platform.Foundation.NSURLResponse
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionDataTask
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSURLSessionTaskDelegateProtocol
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.darwin.NSObject
import platform.posix.AF_INET
import platform.posix.SHUT_RDWR
import platform.posix.SOCK_STREAM
import platform.posix.SOL_SOCKET
import platform.posix.SO_NOSIGPIPE
import platform.posix.SO_REUSEADDR
import platform.posix.accept
import platform.posix.bind
import platform.posix.close
import platform.posix.getsockname
import platform.posix.listen
import platform.posix.memcpy
import platform.posix.recv
import platform.posix.send
import platform.posix.setsockopt
import platform.posix.shutdown
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import platform.posix.socket
import platform.posix.socklen_tVar
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import kotlin.concurrent.AtomicInt
import kotlin.io.encoding.Base64

/**
 * Локальный loopback HTTP-прокси (`127.0.0.1:0`) для потоков HLS с динамическими или
 * строгими HTTP-заголовками (в первую очередь Alloha CDN) в `AVPlayer` на iOS.
 *
 * `AVURLAssetHTTPHeaderFieldsKey` задаёт заголовки статически и не перехватывает запросы
 * сегментов/редиректов. Прокси переписывает ссылки внутри `.m3u8` на локальный порт,
 * пробрасывает все нужные заголовки (включая редиректы), подставляет живой
 * [AllohaEdgeHash.tokenForRequest] на каждый запрос и учитывает [AllohaEdgeHash.bytesLoaded].
 */
internal class IosHlsProxyHttpServer(
    baseHeaders: Map<String, String>,
    private val isAlloha: Boolean,
) {
    private val cleanHeaders: Map<String, String> = baseHeaders.filterKeys { key ->
        !key.equals(AllohaEdgeHash.REQUEST_MARKER, ignoreCase = true) &&
            !(isAlloha && key.equals(AllohaEdgeHash.HEADER, ignoreCase = true))
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val serverFdRef = AtomicInt(-1)
    private val stopped = AtomicInt(0)
    private val redirectDelegate = ProxyRedirectDelegate(cleanHeaders, isAlloha)
    private val urlSession: NSURLSession = NSURLSession.sessionWithConfiguration(
        configuration = NSURLSessionConfiguration.ephemeralSessionConfiguration().apply {
            HTTPShouldSetCookies = false
            URLCache = null
            requestCachePolicy = NSURLRequestReloadIgnoringLocalCacheData
            timeoutIntervalForRequest = UPSTREAM_TIMEOUT_SEC
            timeoutIntervalForResource = UPSTREAM_RESOURCE_TIMEOUT_SEC
        },
        delegate = redirectDelegate,
        delegateQueue = NSOperationQueue(),
    )

    var port: Int = 0
        private set

    fun start(): Int {
        if (port > 0) return port
        val fd = socket(AF_INET, SOCK_STREAM, 0)
        if (fd < 0) error("Failed to create loopback proxy socket")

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
                    error("Failed to bind loopback HLS proxy")
                }
                if (listen(fd, LISTEN_BACKLOG) != 0) {
                    error("Failed to listen on loopback HLS proxy")
                }

                val bound = alloc<sockaddr_in>()
                val len = alloc<socklen_tVar>().apply { value = sizeOf<sockaddr_in>().convert() }
                if (getsockname(fd, bound.ptr.reinterpret<sockaddr>(), len.ptr) != 0) {
                    error("Failed to resolve bound loopback proxy port")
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

    fun proxyUrlFor(upstreamUrl: String): String {
        val ext = guessExtension(upstreamUrl)
        val encoded = Base64.UrlSafe.encode(upstreamUrl.encodeToByteArray()).trimEnd('=')
        return "http://$LOOPBACK_HOST:$port/hls/item.$ext?u=$encoded"
    }

    fun stop() {
        if (!stopped.compareAndSet(0, 1)) return
        val fd = serverFdRef.getAndSet(-1)
        if (fd >= 0) {
            shutdown(fd, SHUT_RDWR)
            close(fd)
        }
        urlSession.invalidateAndCancel()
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

    private suspend fun handleClient(clientFd: Int) {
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

        val targetUrl = extractTargetUrl(parts[1])
        if (targetUrl == null) {
            sendStatus(clientFd, 400, "Bad Request")
            return
        }

        val rangeHeader = lines.drop(1)
            .firstOrNull { it.startsWith("Range:", ignoreCase = true) }
            ?.substringAfter(':')
            ?.trim()

        val upstream = fetchUpstream(targetUrl, method, rangeHeader)
        if (upstream == null) {
            sendStatus(clientFd, 502, "Bad Gateway")
            return
        }

        val finalUrl = upstream.finalUrl ?: targetUrl
        val isPlaylist = looksLikePlaylist(finalUrl, upstream.contentType)
        if (upstream.statusCode in 200..299 && isPlaylist && method == "GET") {
            val text = upstream.body.decodeToString()
            val rewritten = rewritePlaylist(text, finalUrl)
            val bytes = rewritten.encodeToByteArray()
            val headerBlock = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: application/vnd.apple.mpegurl\r\n")
                append("Content-Length: ").append(bytes.size).append("\r\n")
                append("Cache-Control: no-store\r\n")
                append("Connection: close\r\n\r\n")
            }
            if (sendAll(clientFd, headerBlock.encodeToByteArray())) {
                sendAll(clientFd, bytes)
            }
            return
        }

        val isSuccessfulMedia = !isPlaylist && upstream.statusCode in 200..299
        if (isAlloha && isSuccessfulMedia && upstream.body.isNotEmpty()) {
            AllohaEdgeHash.bytesLoaded.addAndGet(upstream.body.size.toLong())
        }

        val contentLength = if (method == "HEAD") {
            upstream.contentLength ?: upstream.body.size.toLong()
        } else {
            upstream.body.size.toLong()
        }
        val headerBlock = buildString {
            append(
                "HTTP/1.1 ",
            ).append(upstream.statusCode).append(' ').append(statusReason(upstream.statusCode)).append("\r\n")
            val ct = upstream.contentType ?: contentTypeForUrl(finalUrl)
            append("Content-Type: ").append(ct).append("\r\n")
            append("Content-Length: ").append(contentLength).append("\r\n")
            upstream.contentRange?.let { append("Content-Range: ").append(it).append("\r\n") }
            append("Accept-Ranges: bytes\r\n")
            append("Connection: close\r\n\r\n")
        }
        if (!sendAll(clientFd, headerBlock.encodeToByteArray())) return
        if (method != "HEAD" && upstream.body.isNotEmpty()) {
            sendAll(clientFd, upstream.body)
        }
    }

    private suspend fun fetchUpstream(
        url: String,
        method: String,
        rangeHeader: String?,
    ): UpstreamResponse? {
        val nsUrl = NSURL.URLWithString(url) ?: return null
        val request = NSMutableURLRequest.requestWithURL(nsUrl).apply {
            setHTTPMethod(method)
            applyRequestHeaders(this, url, cleanHeaders, isAlloha)
            if (rangeHeader != null) {
                setValue(rangeHeader, forHTTPHeaderField = "Range")
            }
        }
        val deferred = CompletableDeferred<UpstreamResponse?>()
        val task: NSURLSessionDataTask = urlSession.dataTaskWithRequest(request) { data, response, error ->
            if (error != null || response == null) {
                deferred.complete(null)
                return@dataTaskWithRequest
            }
            val httpResp = response as? NSHTTPURLResponse
            val statusCode = httpResp?.statusCode?.toInt() ?: 200
            val contentType = httpResp?.allHeaderFields?.entries
                ?.firstOrNull { (k, _) -> k.toString().equals("Content-Type", ignoreCase = true) }
                ?.value?.toString()
            val contentRange = httpResp?.allHeaderFields?.entries
                ?.firstOrNull { (k, _) -> k.toString().equals("Content-Range", ignoreCase = true) }
                ?.value?.toString()
            val contentLength = httpResp?.allHeaderFields?.entries
                ?.firstOrNull { (k, _) -> k.toString().equals("Content-Length", ignoreCase = true) }
                ?.value?.toString()?.toLongOrNull()
            val body = data?.toByteArray() ?: ByteArray(0)
            deferred.complete(
                UpstreamResponse(
                    statusCode = statusCode,
                    contentType = contentType,
                    contentRange = contentRange,
                    contentLength = contentLength,
                    finalUrl = response.URL?.absoluteString,
                    body = body,
                ),
            )
        }
        task.resume()
        return try {
            deferred.await()
        } catch (t: Throwable) {
            task.cancel()
            throw t
        }
    }

    internal fun rewritePlaylist(
        playlistText: String,
        baseUrl: String,
    ): String = playlistText.lines().joinToString("\n") { rawLine ->
        val trimmed = rawLine.trim()
        when {
            trimmed.isEmpty() -> rawLine
            trimmed.startsWith("#") -> {
                if (URI_ATTR_REGEX.containsMatchIn(trimmed)) {
                    URI_ATTR_REGEX.replace(trimmed) { match ->
                        val rawUri = match.groupValues[1]
                        val resolved = resolveUrl(baseUrl, rawUri)
                        """URI="${proxyUrlFor(resolved)}""""
                    }
                } else {
                    rawLine
                }
            }
            else -> {
                val resolved = resolveUrl(baseUrl, trimmed)
                proxyUrlFor(resolved)
            }
        }
    }

    private fun extractTargetUrl(rawTarget: String): String? {
        val query = rawTarget.substringAfter('?', "")
        if (query.isEmpty()) return null
        val encoded = query.split('&')
            .firstOrNull { it.startsWith("u=") }
            ?.substring(2)
            ?.takeIf(String::isNotBlank)
            ?: return null
        val padded = when (encoded.length % 4) {
            2 -> "$encoded=="
            3 -> "$encoded="
            else -> encoded
        }
        val decoded = runCatching { Base64.UrlSafe.decode(padded).decodeToString() }.getOrNull() ?: return null
        return decoded.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    private fun resolveUrl(
        baseUrl: String,
        relative: String,
    ): String {
        if (relative.startsWith("http://") || relative.startsWith("https://")) return relative
        if (relative.startsWith("//")) {
            val scheme = baseUrl.substringBefore("://", "https")
            return "$scheme:$relative"
        }
        val baseNsUrl = NSURL.URLWithString(baseUrl) ?: return relative
        val resolved = NSURL.URLWithString(relative, relativeToURL = baseNsUrl)
        return resolved?.absoluteString ?: relative
    }

    private fun looksLikePlaylist(
        url: String,
        contentType: String?,
    ): Boolean {
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        if (clean.endsWith(".m3u8") || clean.endsWith(".m3u")) return true
        val ct = contentType?.lowercase().orEmpty()
        return ct.contains("mpegurl")
    }

    private fun guessExtension(url: String): String {
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        val ext = clean.substringAfterLast('.', "")
        return when (ext) {
            "m3u8", "m3u" -> "m3u8"
            "ts" -> "ts"
            "m4s" -> "m4s"
            "mp4" -> "mp4"
            "aac" -> "aac"
            "vtt" -> "vtt"
            "key" -> "key"
            else -> if (clean.contains(".m3u8")) "m3u8" else "ts"
        }
    }

    private fun contentTypeForUrl(url: String): String = when (guessExtension(url)) {
        "m3u8" -> "application/vnd.apple.mpegurl"
        "ts" -> "video/mp2t"
        "m4s", "mp4" -> "video/mp4"
        "aac" -> "audio/aac"
        "vtt" -> "text/vtt"
        else -> "application/octet-stream"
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

    private fun sendStatus(
        clientFd: Int,
        code: Int,
        reason: String,
    ) {
        val response = "HTTP/1.1 $code $reason\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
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

    private fun statusReason(code: Int): String = when (code) {
        200 -> "OK"
        206 -> "Partial Content"
        400 -> "Bad Request"
        403 -> "Forbidden"
        404 -> "Not Found"
        416 -> "Range Not Satisfiable"
        502 -> "Bad Gateway"
        else -> "Status"
    }

    private data class UpstreamResponse(
        val statusCode: Int,
        val contentType: String?,
        val contentRange: String?,
        val contentLength: Long?,
        val finalUrl: String?,
        val body: ByteArray,
    )

    private class ProxyRedirectDelegate(
        private val baseHeaders: Map<String, String>,
        private val isAlloha: Boolean,
    ) : NSObject(),
        NSURLSessionTaskDelegateProtocol {
        override fun URLSession(
            session: NSURLSession,
            task: NSURLSessionTask,
            willPerformHTTPRedirection: NSHTTPURLResponse,
            newRequest: NSURLRequest,
            completionHandler: (NSURLRequest?) -> Unit,
        ) {
            val targetUrl = newRequest.URL
            if (targetUrl == null) {
                completionHandler(newRequest)
                return
            }
            val mutable = (newRequest.mutableCopy() as? NSMutableURLRequest)
                ?: NSMutableURLRequest.requestWithURL(targetUrl)
            applyRequestHeaders(mutable, targetUrl.absoluteString.orEmpty(), baseHeaders, isAlloha)
            completionHandler(mutable)
        }
    }

    private companion object {
        const val LOOPBACK_HOST = "127.0.0.1"
        const val LOOPBACK_IPV4_NET_ORDER = 0x0100007Fu
        const val LISTEN_BACKLOG = 32
        const val MAX_HEADER_BYTES = 16 * 1024
        const val UPSTREAM_TIMEOUT_SEC = 15.0
        const val UPSTREAM_RESOURCE_TIMEOUT_SEC = 60.0
        val URI_ATTR_REGEX = Regex("""URI="([^"]+)"""")

        fun applyRequestHeaders(
            request: NSMutableURLRequest,
            targetUrl: String,
            baseHeaders: Map<String, String>,
            isAlloha: Boolean,
        ) {
            baseHeaders.forEach { (name, value) ->
                request.setValue(value, forHTTPHeaderField = name)
            }
            if (isAlloha) {
                AllohaEdgeHash.tokenForRequest(targetUrl)?.let { token ->
                    request.setValue(token, forHTTPHeaderField = AllohaEdgeHash.HEADER)
                }
            }
        }

        fun NSData.toByteArray(): ByteArray {
            val size = length.toInt()
            if (size <= 0) return ByteArray(0)
            val result = ByteArray(size)
            val src = bytes ?: return ByteArray(0)
            result.usePinned { pinned ->
                memcpy(pinned.addressOf(0), src, size.convert())
            }
            return result
        }
    }
}
