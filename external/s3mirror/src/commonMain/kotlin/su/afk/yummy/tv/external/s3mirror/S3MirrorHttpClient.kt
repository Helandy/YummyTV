package su.afk.yummy.tv.external.s3mirror

/** Результат условного GET (поддержка `If-None-Match` / `ETag` для крупных JSON-снапшотов). */
sealed interface ConditionalBytesResult {
    data object NotModified : ConditionalBytesResult
    data class Content(
        val bytes: ByteArray,
        val etag: String?,
        val lastModifiedSec: Long? = null,
    ) : ConditionalBytesResult
}

/**
 * Простой HTTP-клиент для чтения файлов со статического S3/CDN-зеркала по относительному пути.
 */
interface S3MirrorHttpClient {
    fun candidateUrls(relativePath: String): List<String>
    suspend fun fetchText(relativePath: String): Result<String>
    suspend fun fetchBytes(relativePath: String): Result<ByteArray>
    suspend fun fetchBytesConditional(
        relativePath: String,
        ifNoneMatch: String?,
    ): Result<ConditionalBytesResult>

    /**
     * Лёгкая проверка доступности зеркал на старте
     * недоступное зеркало понижается в порядке попыток. По умолчанию ничего не делает.
     */
    suspend fun probeEndpoints() {}
}
