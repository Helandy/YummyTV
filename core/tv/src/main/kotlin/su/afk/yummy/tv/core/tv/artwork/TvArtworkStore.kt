package su.afk.yummy.tv.core.tv.artwork

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.aomedia.avif.android.AvifDecoder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Called sequentially from the TV integration's IO scope, never from the launcher process. */
@Singleton
class TvArtworkStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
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
    fun prepare(url: String?, protected: Set<String>): String? {
        if (url.isNullOrBlank()) return null
        val key = digest(url.toByteArray(Charsets.UTF_8))
        val dir = directory
        if (!dir.isDirectory && !dir.mkdirs()) return null
        // Interrupted writes must not accumulate outside the bounded cache.
        dir.listFiles()?.filter { it.name.startsWith(".") && it.name.endsWith(".tmp") }?.forEach { it.delete() }
        val old = dir.listFiles()?.filter { it.name.startsWith("$key-") && ARTWORK_NAME.matches(it.name) }
            ?.maxByOrNull { it.lastModified() }
        val now = System.currentTimeMillis()
        if (old != null && now - old.lastModified() in 0 until FRESH_MILLIS) return uri(old)

        return try {
            val request = Request.Builder().url(url).header("Accept", "image/avif,image/webp,image/png,image/jpeg,image/*;q=0.8").build()
            val bytes = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Poster HTTP ${response.code}")
                val body = response.body ?: throw IOException("Empty poster")
                body.byteStream().use(::readLimited)
            }
            val kind = imageKind(bytes) ?: throw IOException("Unsupported poster format")
            val (stored, extension) = if (kind == "avif") decodeAndCompress(bytes) to "webp" else bytes to kind
            val name = "$key-${digest(bytes)}.$extension"
            val file = File(dir, name)
            if (!file.isFile) {
                if (!makeRoom(dir, stored.size.toLong(), protected + listOfNotNull(old?.name))) return old?.let(::uri)
                val tmp = File(dir, ".$name.tmp")
                try {
                    tmp.outputStream().use { it.write(stored) }
                    if (!tmp.renameTo(file)) throw IOException("Cannot save TV poster")
                } finally {
                    tmp.delete()
                }
            }
            file.setLastModified(now)
            uri(file)
        } catch (_: Exception) {
            old?.let(::uri)
        } catch (_: LinkageError) {
            old?.let(::uri)
        } catch (_: OutOfMemoryError) {
            old?.let(::uri)
        }
    }

    private fun uri(file: File): String = Uri.Builder().scheme("content")
        .authority("${context.packageName}.tvart").appendPath(file.name).build().toString()

    private fun decodeAndCompress(bytes: ByteArray): ByteArray {
        val buffer = ByteBuffer.allocateDirect(bytes.size).apply { put(bytes); rewind() }
        val info = AvifDecoder.Info()
        if (!AvifDecoder.getInfo(buffer, buffer.remaining(), info) || info.width <= 0 || info.height <= 0 ||
            info.width.toLong() * info.height.toLong() > MAX_DECODE_PIXELS
        ) throw IOException("AVIF dimensions unsupported")
        val full = Bitmap.createBitmap(info.width, info.height, Bitmap.Config.ARGB_8888)
        var scaled: Bitmap? = null
        try {
            buffer.rewind()
            if (!AvifDecoder.decode(buffer, buffer.remaining(), full)) throw IOException("AVIF decode failed")
            // Never enlarge; a bounded output keeps memory, disk and launcher decoding predictable.
            val factor = minOf(1.0, 720.0 / info.width, 1080.0 / info.height)
            scaled = if (factor < 1.0) Bitmap.createScaledBitmap(
                full, (info.width * factor).roundToInt().coerceAtLeast(1),
                (info.height * factor).roundToInt().coerceAtLeast(1), true,
            ) else full
            val result = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSLESS
            } else {
                @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
            }
            // API 29 WEBP at 100 is lossless; on API 24–28 it is high-quality lossy.
            // Lossless quality controls encoding effort, not visual quality; avoid max CPU on TV.
            val effort = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) 60 else 100
            if (!scaled.compress(format, effort, BoundedOutputStream(result, MAX_ARTWORK_BYTES))) {
                throw IOException("WebP encoding failed")
            }
            return result.toByteArray()
        } finally {
            if (scaled != null && scaled !== full) scaled.recycle()
            full.recycle()
        }
    }

    private companion object {
        const val MAX_DECODE_PIXELS = 8_000_000L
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

private class BoundedOutputStream(private val target: OutputStream, private val limit: Int) : OutputStream() {
    private var written = 0
    override fun write(value: Int) {
        if (++written > limit) throw IOException("Encoded poster is too large")
        target.write(value)
    }
    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        if (length > limit - written) throw IOException("Encoded poster is too large")
        written += length
        target.write(bytes, offset, length)
    }
}
