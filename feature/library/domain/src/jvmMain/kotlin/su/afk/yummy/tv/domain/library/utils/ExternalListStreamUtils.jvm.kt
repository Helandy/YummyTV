package su.afk.yummy.tv.domain.library.utils

import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream

private const val IO_BUFFER_SIZE = 8 * 1024

internal actual fun ByteArray.gunzipBounded(maxBytes: Int): ByteArray = try {
    GZIPInputStream(ByteArrayInputStream(this)).use { input ->
        input.readBounded(initialCapacity = minOf(size * 4, maxBytes), maxBytes = maxBytes)
    }
} catch (error: ExternalListParseException) {
    throw error
} catch (error: Exception) {
    throw ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT, error)
}

private fun GZIPInputStream.readBounded(
    initialCapacity: Int,
    maxBytes: Int,
): ByteArray {
    val output = ByteArrayOutputStream(initialCapacity)
    val buffer = ByteArray(IO_BUFFER_SIZE)
    var total = 0
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        total += read
        if (total > maxBytes) {
            throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
        }
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}
