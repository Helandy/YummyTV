package su.afk.yummy.tv.core.tv.artwork

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.aomedia.avif.android.AvifDecoder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Called sequentially from the TV integration's IO scope, never from the launcher process. */
internal class TvArtworkStore(
    private val context: Context,
    okHttpClient: OkHttpClient,
) {
    private val client = okHttpClient.newBuilder().callTimeout(12, TimeUnit.SECONDS).build()
    private val directory get() = File(context.noBackupFilesDir, TV_ARTWORK_DIR)

    fun localName(uri: String?): String? {
        if (uri.isNullOrBlank()) return null
        val parsed = Uri.parse(uri)
        return parsed.takeIf { it.scheme == "content" && it.authority == "${context.packageName}.tvart" }
            ?.pathSegments?.singleOrNull()?.takeIf(ARTWORK_NAME::matches)
    }

    fun isUsable(uri: String?): Boolean {
        if (uri.isNullOrBlank()) return false
        val local = localName(uri) ?: return true
        return File(directory, local).isFile
    }

    /** A failed refresh keeps the old copy; callers can also keep their previous poster URI. */
    suspend fun prepare(
        url: String?,
        protected: Set<String>,
    ): String? {
        if (url.isNullOrBlank()) return null
        val key = artworkCacheKey(url)
        val dir = directory
        if (!dir.isDirectory && !dir.mkdirs()) return null
        // Interrupted writes must not accumulate outside the bounded cache.
        dir.listFiles()?.filter { it.name.startsWith(".") && it.name.endsWith(".tmp") }?.forEach { it.delete() }
        val old = dir.listFiles()?.filter { it.name.startsWith("$key-") && ARTWORK_NAME.matches(it.name) }
            ?.maxByOrNull { it.lastModified() }
        val now = System.currentTimeMillis()
        if (old != null && now - old.lastModified() in 0 until FRESH_MILLIS) return uri(old)

        return try {
            val request = Request.Builder().url(
                url,
            ).header("Accept", "image/avif,image/webp,image/png,image/jpeg,image/*;q=0.8").build()
            val bytes = download(request)
            val kind = imageKind(bytes) ?: throw IOException("Unsupported poster format")
            val extension = if (kind == "avif") "webp" else kind
            val name = "$key-${digest(bytes)}.$extension"
            val file = File(dir, name)
            if (!file.isFile) {
                // A stale but unchanged image does not need another AVIF decode.
                val stored = if (kind == "avif") decodeAndCompress(bytes) else bytes
                if (!makeRoom(dir, stored.size.toLong(), protected + listOfNotNull(old?.name))) return old?.let(::uri)
                writeAtomically(dir, name, file, stored)
            }
            file.setLastModified(now)
            uri(file)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            old?.let(::uri)
        } catch (_: LinkageError) {
            old?.let(::uri)
        } catch (_: OutOfMemoryError) {
            old?.let(::uri)
        }
    }

    private suspend fun download(request: Request): ByteArray = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(
                call: Call,
                error: IOException,
            ) {
                continuation.resumeWith(Result.failure(error))
            }

            override fun onResponse(
                call: Call,
                response: Response,
            ) {
                val result = runCatching {
                    response.use {
                        if (!it.isSuccessful) throw IOException("Poster HTTP ${it.code}")
                        val body = it.body ?: throw IOException("Empty poster")
                        body.byteStream().use(::readLimited)
                    }
                }
                continuation.resumeWith(result)
            }
        })
    }

    private fun uri(file: File): String = Uri.Builder().scheme("content")
        .authority("${context.packageName}.tvart").appendPath(file.name).build().toString()

    private fun writeAtomically(
        dir: File,
        name: String,
        target: File,
        bytes: ByteArray,
    ) {
        val tmp = File(dir, ".$name.tmp")
        try {
            tmp.outputStream().use { it.write(bytes) }
            if (!tmp.renameTo(target)) throw IOException("Cannot save TV poster")
        } finally {
            tmp.delete()
        }
    }

    private fun decodeAvifBitmap(bytes: ByteArray): Bitmap {
        val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            rewind()
        }
        val info = AvifDecoder.Info()
        val hasValidInfo = AvifDecoder.getInfo(buffer, buffer.remaining(), info) && info.width > 0 && info.height > 0
        if (!hasValidInfo || info.width.toLong() * info.height.toLong() > MAX_DECODE_PIXELS) {
            throw IOException("AVIF dimensions unsupported")
        }
        val full = Bitmap.createBitmap(info.width, info.height, Bitmap.Config.ARGB_8888)
        val decoded = runCatching {
            buffer.rewind()
            AvifDecoder.decode(buffer, buffer.remaining(), full)
        }.onFailure { full.recycle() }.getOrThrow()
        if (!decoded) {
            full.recycle()
            throw IOException("AVIF decode failed")
        }
        return full
    }

    private fun decodeAndCompress(bytes: ByteArray): ByteArray {
        val full = decodeAvifBitmap(bytes)
        var scaled: Bitmap? = null
        try {
            // Never enlarge; a bounded output keeps memory, disk and launcher decoding predictable.
            val factor = minOf(1.0, 720.0 / full.width, 1080.0 / full.height)
            scaled = if (factor < 1.0) {
                Bitmap.createScaledBitmap(
                    full,
                    (full.width * factor).roundToInt().coerceAtLeast(1),
                    (full.height * factor).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                full
            }
            val result = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            // Use lossy WebP on all supported Android versions to keep TV CPU and cache use down.
            if (!scaled.compress(format, 85, BoundedOutputStream(result, MAX_ARTWORK_BYTES))) {
                throw IOException("WebP encoding failed")
            }
            return result.toByteArray()
        } finally {
            if (scaled != null && scaled !== full) scaled.recycle()
            full.recycle()
        }
    }

    private companion object {
        const val MAX_DECODE_PIXELS = 4_000_000L
    }
}

private fun readLimited(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        if (total > MAX_ARTWORK_BYTES) throw IOException("Poster is too large")
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private class BoundedOutputStream(
    private val target: OutputStream,
    private val limit: Int,
) : OutputStream() {
    private var written = 0
    override fun write(value: Int) {
        if (++written > limit) throw IOException("Encoded poster is too large")
        target.write(value)
    }
    override fun write(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    ) {
        if (length > limit - written) throw IOException("Encoded poster is too large")
        written += length
        target.write(bytes, offset, length)
    }
}
