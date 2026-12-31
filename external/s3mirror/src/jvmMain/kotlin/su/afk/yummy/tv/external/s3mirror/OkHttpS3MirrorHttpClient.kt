package su.afk.yummy.tv.external.s3mirror

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Читает статические файлы из S3/CDN-зеркала поверх общего [Call.Factory] (`OkHttpClient`).
 * Поддерживает несколько базовых URL через [endpointSelector]: при транспортном сбое или 5xx/403
 * недоступное зеркало понижается до конца текущего запуска приложения, а 404 зеркало не понижает.
 */
class OkHttpS3MirrorHttpClient(
    private val callFactory: Call.Factory,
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
        it.toString(Charsets.UTF_8)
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
                val reqBuilder = Request.Builder().url(url).get()
                if (!ifNoneMatch.isNullOrBlank()) {
                    reqBuilder.header("If-None-Match", ifNoneMatch)
                }
                val headerName = headerNameProvider()?.trim().orEmpty()
                val token = tokenProvider()?.trim().orEmpty()
                if (headerName.isNotEmpty() && token.isNotEmpty()) {
                    reqBuilder.header(headerName, token)
                }
                callFactory.newCall(reqBuilder.build()).execute().use { response ->
                    when (response.code) {
                        304 -> {
                            endpointSelector.markAvailable(base)
                            return@withContext Result.success(ConditionalBytesResult.NotModified)
                        }

                        in 200..299 -> {
                            endpointSelector.markAvailable(base)
                            val bytes = response.body.bytes()
                            val etag = response.header("ETag")
                            val lastModifiedSec = parseLastModifiedSec(response.header("Last-Modified"))
                            return@withContext Result.success(
                                ConditionalBytesResult.Content(bytes, etag, lastModifiedSec),
                            )
                        }

                        404 -> {
                            // 404 означает, что хост доступен, но объекта нет — зеркало не понижаем.
                            lastError = IOException("HTTP 404 for $url")
                        }

                        403, in 500..599 -> {
                            endpointSelector.markUnavailable(base)
                            lastError = IOException("HTTP ${response.code} for $url")
                        }

                        else -> {
                            lastError = IOException("HTTP ${response.code} for $url")
                        }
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

    /**
     * Дёргает `<origin>/cdn-cgi/trace`: его отдаёт сам edge Cloudflare
     * Любой HTTP-ответ означает, что edge достижим; зеркало понижается только при
     * сетевом сбое или таймауте (5xx/403 понижает общий перехватчик, как и для остальных запросов).
     */
    override suspend fun probeEndpoints() = withContext(Dispatchers.IO) {
        for (base in endpointSelector.orderedBaseUrls()) {
            val origin = base.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}:${it.port}" } ?: continue
            try {
                val request = Request.Builder().url("$origin/cdn-cgi/trace").get().build()
                callFactory.newCall(request).execute().use { }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                endpointSelector.markUnavailable(base)
            }
        }
    }

    private fun parseLastModifiedSec(header: String?): Long? {
        val raw = header?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching {
            ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond()
        }.getOrNull()
    }
}
