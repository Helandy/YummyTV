package su.afk.yummy.tv.feature.player.extractor.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpMethod
import io.ktor.util.toMap
import su.afk.yummy.tv.core.network.HttpTimeouts
import su.afk.yummy.tv.core.network.NetworkTimeouts
import su.afk.yummy.tv.feature.player.extractor.common.decodeCharset

interface PlayerHttpClient {
    suspend fun getText(
        url: String,
        headers: Map<String, String> = emptyMap(),
        followRedirects: Boolean = true,
    ): PlayerHttpResponse

    /**
     * Загружает бинарный ответ без декодирования тела в UTF-8 `String`
     * (избегает лишних аллокаций при потоковой загрузке медиа-сегментов).
     */
    suspend fun getBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): PlayerBinaryResponse {
        val response = getText(url = url, headers = headers)
        return PlayerBinaryResponse(
            statusCode = response.statusCode,
            bodyBytes = response.bodyBytes,
            headers = response.headers,
        )
    }

    suspend fun postText(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
    ): PlayerHttpResponse

    suspend fun head(
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): PlayerHttpResponse
}

class PlayerBinaryResponse(
    val statusCode: Int,
    val bodyBytes: ByteArray,
    val headers: Map<String, List<String>> = emptyMap(),
) {
    val isSuccess: Boolean = statusCode in HTTP_OK_START..HTTP_OK_END

    private companion object {
        const val HTTP_OK_START = 200
        const val HTTP_OK_END = 299
    }
}

data class PlayerHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, List<String>>,
    val bodyBytes: ByteArray = body.encodeToByteArray(),
) {
    val isSuccess: Boolean = statusCode in HTTP_OK_START..HTTP_OK_END
    val setCookieHeader: String
        get() = headers.entries
            .firstOrNull { it.key.equals("Set-Cookie", ignoreCase = true) }
            ?.value
            ?.joinToString("; ") { it.split(";").first() }
            .orEmpty()

    fun body(charsetName: String): String = bodyBytes.decodeCharset(charsetName)

    private companion object {
        const val HTTP_OK_START = 200
        const val HTTP_OK_END = 299
    }
}

internal class KtorPlayerHttpClient(
    private val httpClient: HttpClient,
) : PlayerHttpClient {

    override suspend fun getText(
        url: String,
        headers: Map<String, String>,
        followRedirects: Boolean,
    ): PlayerHttpResponse = execute(url = url, method = HttpMethod.Get, headers = headers)

    override suspend fun getBytes(
        url: String,
        headers: Map<String, String>,
    ): PlayerBinaryResponse {
        val response: HttpResponse = httpClient.request(url) {
            method = HttpMethod.Get
            expectSuccess = false
            headers.forEach { (key, value) -> header(key, value) }
            timeout {
                connectTimeoutMillis = NetworkTimeouts.ResolveGet.connectMs
                requestTimeoutMillis = NetworkTimeouts.ResolveGet.requestMs
            }
        }
        return PlayerBinaryResponse(
            statusCode = response.status.value,
            bodyBytes = response.bodyAsBytes(),
            headers = response.headers.toMap(),
        )
    }

    override suspend fun postText(
        url: String,
        body: String,
        headers: Map<String, String>,
    ): PlayerHttpResponse = execute(
        url = url,
        method = HttpMethod.Post,
        headers = headers,
        body = body,
        timeouts = NetworkTimeouts.ResolvePost,
    )

    override suspend fun head(
        url: String,
        headers: Map<String, String>,
    ): PlayerHttpResponse = execute(url = url, method = HttpMethod.Head, headers = headers)

    private suspend fun execute(
        url: String,
        method: HttpMethod,
        headers: Map<String, String>,
        body: String? = null,
        timeouts: HttpTimeouts = NetworkTimeouts.ResolveGet,
    ): PlayerHttpResponse {
        val response: HttpResponse = httpClient.request(url) {
            this.method = method
            expectSuccess = false
            headers.forEach { (key, value) -> header(key, value) }
            if (body != null) setBody(body)
            timeout {
                connectTimeoutMillis = timeouts.connectMs
                requestTimeoutMillis = timeouts.requestMs
            }
        }

        val bytes = if (method == HttpMethod.Head) byteArrayOf() else response.bodyAsBytes()
        return PlayerHttpResponse(
            statusCode = response.status.value,
            body = bytes.decodeToString(),
            headers = response.headers.toMap(),
            bodyBytes = bytes,
        )
    }
}
