package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.time.Duration
import java.util.Base64
import java.util.concurrent.Executors

/**
 * Локальный HTTP-прокси на `127.0.0.1` для передачи произвольных HTTP-заголовков (`Cookie`, `Origin`,
 * `Authorization` и др.) в `libvlc`, который напрямую поддерживает только `Referer` и `User-Agent`.
 * Пробрасывает `Range`-запросы и переписывает относительные/абсолютные ссылки в HLS `.m3u8`.
 */
internal class VlcHttpHeaderProxy : AutoCloseable {
    private val token = generateToken()
    private val executor = Executors.newCachedThreadPool { task ->
        Thread(task, "vlc-header-proxy").apply { isDaemon = true }
    }
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(15))
        .build()

    @Volatile
    private var activeHeaders: Map<String, String> = emptyMap()

    private val server: HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext(STREAM_PATH, ::handleExchange)
        executor = this@VlcHttpHeaderProxy.executor
        start()
    }

    val port: Int get() = server.address.port

    fun register(
        upstreamUrl: String,
        headers: Map<String, String>,
    ): String {
        validateHeaders(headers)
        activeHeaders = headers.toMap()
        return proxyUrlFor(upstreamUrl)
    }

    private fun proxyUrlFor(upstreamUrl: String): String {
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(upstreamUrl.toByteArray(StandardCharsets.UTF_8))
        return "http://127.0.0.1:$port$STREAM_PATH?t=$token&u=$encoded"
    }

    private fun handleExchange(exchange: HttpExchange) {
        try {
            val method = exchange.requestMethod.uppercase()
            if (method != "GET" && method != "HEAD") {
                exchange.sendResponseHeaders(405, -1)
                return
            }
            val params = parseQuery(exchange.requestURI.rawQuery.orEmpty())
            if (params["t"] != token) {
                exchange.sendResponseHeaders(403, -1)
                return
            }
            val rawEncoded = params["u"]
            val upstreamUri = runCatching {
                val decoded = String(Base64.getUrlDecoder().decode(rawEncoded), StandardCharsets.UTF_8)
                URI.create(decoded)
            }.getOrNull()
            if (upstreamUri == null || upstreamUri.scheme?.lowercase() !in setOf("http", "https") ||
                upstreamUri.host.isNullOrBlank()
            ) {
                exchange.sendResponseHeaders(400, -1)
                return
            }

            val reqBuilder = HttpRequest.newBuilder(upstreamUri)
                .timeout(Duration.ofSeconds(30))
                .method(method, HttpRequest.BodyPublishers.noBody())

            for ((key, value) in activeHeaders) {
                if (key.lowercase() !in RESTRICTED_REQUEST_HEADERS) {
                    reqBuilder.header(key, value)
                }
            }
            exchange.requestHeaders.getFirst("Range")?.let { range ->
                reqBuilder.header("Range", range)
            }

            val upstreamResponse = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofInputStream())
            val status = upstreamResponse.statusCode()
            val contentType = upstreamResponse.headers().firstValue("content-type").orElse("")
            val isPlaylist = method == "GET" && status in 200..299 && isHlsPlaylist(upstreamResponse.uri(), contentType)

            upstreamResponse.body().use { bodyStream ->
                writeUpstreamResponse(
                    exchange = exchange,
                    upstreamResponse = upstreamResponse,
                    bodyStream = bodyStream,
                    method = method,
                    status = status,
                    contentType = contentType,
                    isPlaylist = isPlaylist,
                )
            }
        } catch (_: Exception) {
            runCatching { exchange.sendResponseHeaders(502, -1) }
        } finally {
            runCatching { exchange.close() }
        }
    }

    private fun writeUpstreamResponse(
        exchange: HttpExchange,
        upstreamResponse: HttpResponse<java.io.InputStream>,
        bodyStream: java.io.InputStream,
        method: String,
        status: Int,
        contentType: String,
        isPlaylist: Boolean,
    ) {
        if (isPlaylist) {
            val text = bodyStream.readBytes().toString(StandardCharsets.UTF_8)
            val rewritten = if (text.trimStart().startsWith("#EXTM3U")) {
                rewriteHlsPlaylist(text, upstreamResponse.uri(), ::proxyUrlFor)
            } else {
                text
            }
            val bytes = rewritten.toByteArray(StandardCharsets.UTF_8)
            if (contentType.isNotBlank()) {
                exchange.responseHeaders.set("Content-Type", contentType)
            } else {
                exchange.responseHeaders.set("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8")
            }
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { out -> out.write(bytes) }
            return
        }
        copyResponseHeader(upstreamResponse, exchange, "Content-Type")
        copyResponseHeader(upstreamResponse, exchange, "Content-Range")
        copyResponseHeader(upstreamResponse, exchange, "Accept-Ranges")
        val contentLength = upstreamResponse.headers().firstValueAsLong("content-length").orElse(-1L)
        if (method == "HEAD") {
            if (contentLength >= 0) {
                exchange.responseHeaders.set("Content-Length", contentLength.toString())
            }
            exchange.sendResponseHeaders(status, -1)
            return
        }
        val responseLength = if (contentLength >= 0) contentLength else 0L
        exchange.sendResponseHeaders(status, responseLength)
        exchange.responseBody.use { out ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = bodyStream.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
            }
        }
    }

    override fun close() {
        runCatching { server.stop(0) }
        executor.shutdownNow()
    }

    internal companion object {
        private const val STREAM_PATH = "/stream"
        private val DIRECT_VLC_HEADERS = setOf("referer", "user-agent")
        private val RESTRICTED_REQUEST_HEADERS = setOf("connection", "content-length", "expect", "host", "upgrade")
        private val HEADER_KEY_REGEX = Regex("[A-Za-z0-9_-]+")
        private val HLS_URI_ATTR_REGEX = Regex("""URI="([^"]+)"""")

        fun needsProxy(headers: Map<String, String>): Boolean = headers.keys.any {
            it.lowercase() !in DIRECT_VLC_HEADERS
        }

        fun validateHeaders(headers: Map<String, String>) {
            for ((key, value) in headers) {
                require(HEADER_KEY_REGEX.matches(key)) { "Invalid HTTP header name: $key" }
                require(value.none { it.isISOControl() }) { "Invalid HTTP header value for $key" }
            }
        }

        internal fun rewriteHlsPlaylist(
            playlist: String,
            baseUri: URI,
            wrapUrl: (String) -> String,
        ): String = playlist.lineSequence().joinToString("\n") { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> line
                trimmed.startsWith("#") -> {
                    HLS_URI_ATTR_REGEX.replace(line) { match ->
                        val rawRef = match.groupValues[1]
                        val resolved = resolveUrl(baseUri, rawRef) ?: return@replace match.value
                        """URI="${wrapUrl(resolved)}""""
                    }
                }

                else -> resolveUrl(baseUri, trimmed)?.let(wrapUrl) ?: line
            }
        }

        private fun resolveUrl(
            baseUri: URI,
            ref: String,
        ): String? = runCatching {
            val resolved = baseUri.resolve(ref)
            if (resolved.scheme?.lowercase() in setOf("http", "https")) resolved.toASCIIString() else null
        }.getOrNull()

        private fun isHlsPlaylist(
            uri: URI,
            contentType: String,
        ): Boolean {
            val ct = contentType.lowercase()
            if (ct.contains("mpegurl") || ct.contains("vnd.apple.mpegurl")) return true
            val path = uri.path?.lowercase().orEmpty()
            return path.endsWith(".m3u8") || path.endsWith(".m3u")
        }

        private fun copyResponseHeader(
            upstream: HttpResponse<*>,
            exchange: HttpExchange,
            name: String,
        ) {
            upstream.headers().firstValue(name).ifPresent { value ->
                exchange.responseHeaders.set(name, value)
            }
        }

        private fun parseQuery(query: String): Map<String, String> {
            if (query.isBlank()) return emptyMap()
            return query.split('&').mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = URLDecoder.decode(part.substring(0, idx), StandardCharsets.UTF_8)
                val value = URLDecoder.decode(part.substring(idx + 1), StandardCharsets.UTF_8)
                key to value
            }.toMap()
        }

        private fun generateToken(): String {
            val bytes = ByteArray(18)
            SecureRandom().nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
