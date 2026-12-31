package su.afk.yummy.tv.core.tv.artwork

import java.io.File
import java.security.MessageDigest

internal const val TV_ARTWORK_DIR = "tv_channel_artwork"
internal const val MAX_CACHE_BYTES = 10L * 1024 * 1024
internal const val MAX_ARTWORK_BYTES = 8 * 1024 * 1024
internal const val FRESH_MILLIS = 7L * 24 * 60 * 60 * 1000

/** Names contain hashes only: no URLs, credentials or path segments are exposed by the provider. */
internal val ARTWORK_NAME = Regex("^[a-f0-9]{64}-[a-f0-9]{64}\\.(jpg|png|webp)$")

internal fun digest(value: ByteArray): String = MessageDigest.getInstance("SHA-256")
    .digest(value).joinToString("") { "%02x".format(it.toInt() and 0xff) }

// A new namespace migrates earlier lossless AVIF conversions to lossy WebP one card at a time.
internal fun artworkCacheKey(url: String): String = digest("lossy-v1\u0000$url".toByteArray(Charsets.UTF_8))

internal fun imageKind(bytes: ByteArray): String? = when {
    bytes.size >= 3 && bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() && bytes[2] == 0xff.toByte() -> "jpg"
    bytes.size >= 8 &&
        bytes.copyOfRange(
            0,
            8,
        ).contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) -> "png"
    bytes.size >= 12 && bytes.copyOfRange(0, 4).contentEquals("RIFF".toByteArray()) &&
        bytes.copyOfRange(8, 12).contentEquals("WEBP".toByteArray()) -> "webp"
    bytes.size >= 16 && bytes.copyOfRange(4, 8).contentEquals("ftyp".toByteArray()) &&
        (8 until minOf(bytes.size - 3, 128) step 4).any { offset ->
            bytes.copyOfRange(offset, offset + 4).let {
                it.contentEquals("avif".toByteArray()) ||
                    it.contentEquals("avis".toByteArray())
            }
        } -> "avif"
    else -> null
}

/** Remove least recently used inactive entries. Active provider URIs are never evicted. */
internal fun makeRoom(
    directory: File,
    incoming: Long,
    protected: Set<String>,
    maxBytes: Long = MAX_CACHE_BYTES,
): Boolean {
    if (incoming < 0 || incoming > maxBytes) return false
    val files = directory.listFiles()?.filter { it.isFile && ARTWORK_NAME.matches(it.name) }.orEmpty()
    var size = files.sumOf { it.length() }
    for (file in files.filterNot { it.name in protected }.sortedBy { it.lastModified() }) {
        if (size + incoming <= maxBytes) break
        val length = file.length()
        if (file.delete()) size -= length
    }
    return size + incoming <= maxBytes
}
