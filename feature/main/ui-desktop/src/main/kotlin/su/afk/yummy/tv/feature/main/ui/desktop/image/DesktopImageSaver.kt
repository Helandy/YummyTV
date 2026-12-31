package su.afk.yummy.tv.feature.main.ui.desktop.image

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.UUID

/** Downloads into a temporary file first; existing user files are never replaced. */
internal class DesktopImageSaver(
    private val client: HttpClient,
    private val maxBytes: Long = MAX_BYTES,
) {
    suspend fun save(
        url: String,
        directory: Path,
    ): Path = withContext(Dispatchers.IO) {
        val normalized = if (url.startsWith("//")) "https:$url" else url
        val uri = URI(normalized)
        require(uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) { "Unsupported image URL" }
        require(!uri.host.isNullOrBlank() && uri.userInfo == null) { "Invalid image URL" }
        require(Files.isDirectory(directory)) { "Not a directory" }
        val temp = Files.createTempFile(directory, ".yummytv-image-", ".part")
        try {
            var extension = "bin"
            client.prepareGet(normalized) {
                header(HttpHeaders.AcceptEncoding, "identity")
            }.execute { response ->
                check(response.status.isSuccess()) { "Image HTTP ${response.status.value}" }
                val type = response.headers[HttpHeaders.ContentType]?.substringBefore(';')?.trim()?.lowercase()
                require(type == null || (!type.startsWith("text/") && type != "application/json")) {
                    "Response is not an image"
                }
                extension = imageExtension(type, uri.path.orEmpty())
                val expected = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                check(expected == null || expected in 1..maxBytes) { "Invalid image length" }
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                Files.newOutputStream(
                    temp,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                ).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = channel.readAvailable(buffer)
                        if (count < 0) break
                        if (count > 0) {
                            total += count
                            check(total <= maxBytes) { "Image is too large" }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                check(total > 0) { "Empty image" }
                check(expected == null || expected == total) { "Incomplete image" }
            }
            currentCoroutineContext().ensureActive()
            // No REPLACE_EXISTING: a collision or a file created concurrently cannot be overwritten.
            Files.move(temp, directory.resolve("yummytv-${UUID.randomUUID()}.$extension"))
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    companion object {
        internal const val MAX_BYTES = 50L * 1024 * 1024
        internal fun imageExtension(
            contentType: String?,
            path: String,
        ): String = when (contentType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/avif" -> "avif"
            "image/bmp" -> "bmp"
            else -> path.substringAfterLast('.', "").lowercase().let {
                when (it) {
                    "jpg", "jpeg", "png", "webp", "gif", "avif", "bmp" -> it
                    else -> "bin"
                }
            }
        }
    }
}
