package su.afk.yummy.tv.external.s3mirror

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.readRawBytes
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

/**
 * KMP-реализация [S3MirrorHttpClient] поверх Ktor [HttpClient] (используется на iOS).
 * Повторяет поведение `OkHttpS3MirrorHttpClient`: при транспортном сбое или 5xx/403
 * недоступное зеркало понижается до конца текущего запуска, 404 зеркало не понижает.
 */
class KtorS3MirrorHttpClient(
    private val httpClient: HttpClient,
    private val endpointSelector: S3MirrorEndpointSelector,
    private val headerNameProvider: () -> String? = { null },
    private val tokenProvider: () -> String? = { null },
) : S3MirrorHttpClient {

    override fun candidateUrls(relativePath: String): List<String> {
        val clean = relativePath.trim().trimStart('/')
        if (clean.isEmpty()) return emptyList()
        return endpointSelector.orderedBaseUrls().map { base -> "$base/$clean" }
    }

    override suspend fun fetchText(relativePath: String): Result<String> = fetchBytes(relativePath).map {
        it.decodeToString()
    }

    override suspend fun fetchBytes(relativePath: String): Result<ByteArray> =
        fetchBytesConditional(relativePath, ifNoneMatch = null).mapCatching { result ->
            when (result) {
                is ConditionalBytesResult.Content -> result.bytes
                ConditionalBytesResult.NotModified -> throw IOException("Unexpected 304 without If-None-Match")
            }
        }

    override suspend fun fetchBytesConditional(
        relativePath: String,
        ifNoneMatch: String?,
    ): Result<ConditionalBytesResult> = withContext(Dispatchers.IO) {
        val clean = relativePath.trim().trimStart('/')
        val bases = endpointSelector.orderedBaseUrls()
        if (clean.isEmpty() || bases.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("S3 mirror base URL is not configured"))
        }
        var lastError: Throwable? = null
        for (base in bases) {
            val url = "$base/$clean"
            try {
                val response = httpClient.get(url) {
                    expectSuccess = false
                    if (!ifNoneMatch.isNullOrBlank()) {
                        header("If-None-Match", ifNoneMatch)
                    }
                    val headerName = headerNameProvider()?.trim().orEmpty()
                    val token = tokenProvider()?.trim().orEmpty()
                    if (headerName.isNotEmpty() && token.isNotEmpty()) {
                        header(headerName, token)
                    }
                }
                when (val code = response.status.value) {
                    304 -> {
                        endpointSelector.markAvailable(base)
                        return@withContext Result.success(ConditionalBytesResult.NotModified)
                    }

                    in 200..299 -> {
                        endpointSelector.markAvailable(base)
                        val bytes = response.readRawBytes()
                        val etag = response.headers["ETag"]
                        return@withContext Result.success(
                            ConditionalBytesResult.Content(bytes, etag, lastModifiedSec = null),
                        )
                    }

                    404 -> {
                        lastError = IOException("HTTP 404 for $url")
                    }

                    403, in 500..599 -> {
                        endpointSelector.markUnavailable(base)
                        lastError = IOException("HTTP $code for $url")
                    }

                    else -> {
                        lastError = IOException("HTTP $code for $url")
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                endpointSelector.markUnavailable(base)
                lastError = e
            }
        }
        Result.failure(lastError ?: IOException("Failed to fetch $relativePath from S3 mirror"))
    }

    override suspend fun probeEndpoints() = withContext(Dispatchers.IO) {
        for (base in endpointSelector.orderedBaseUrls()) {
            val origin = runCatching {
                val parsed = Url(base)
                val portPart = if (parsed.specifiedPort != 0) ":${parsed.specifiedPort}" else ""
                "${parsed.protocol.name}://${parsed.host}$portPart"
            }.getOrNull() ?: continue
            try {
                httpClient.get("$origin/cdn-cgi/trace") {
                    expectSuccess = false
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                endpointSelector.markUnavailable(base)
            }
        }
    }
}
