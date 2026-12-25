@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.domain.library.utils

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.zlib.MAX_WBITS
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2
import platform.zlib.z_stream
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException

private const val IO_BUFFER_SIZE = 8 * 1024

internal actual fun ByteArray.gunzipBounded(maxBytes: Int): ByteArray = memScoped {
    val stream = alloc<z_stream>()
    val initStatus = inflateInit2(stream.ptr, MAX_WBITS + 16)
    if (initStatus != Z_OK) {
        throw ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT)
    }
    val chunks = mutableListOf<ByteArray>()
    var total = 0
    try {
        this@gunzipBounded.usePinned { inputPinned ->
            stream.next_in = inputPinned.addressOf(0).reinterpret()
            stream.avail_in = size.toUInt()
            val outBuf = ByteArray(IO_BUFFER_SIZE)
            while (true) {
                val status = outBuf.usePinned { outPinned ->
                    stream.next_out = outPinned.addressOf(0).reinterpret()
                    stream.avail_out = outBuf.size.toUInt()
                    inflate(stream.ptr, Z_NO_FLUSH)
                }
                val produced = outBuf.size - stream.avail_out.toInt()
                if (produced > 0) {
                    total += produced
                    if (total > maxBytes) {
                        throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
                    }
                    chunks += outBuf.copyOf(produced)
                }
                when (status) {
                    Z_STREAM_END -> break
                    Z_OK -> if (produced == 0 && stream.avail_in == 0u) {
                        throw ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT)
                    }
                    else -> throw ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT)
                }
            }
        }
    } finally {
        inflateEnd(stream.ptr)
    }
    val result = ByteArray(total)
    var offset = 0
    for (chunk in chunks) {
        chunk.copyInto(result, offset)
        offset += chunk.size
    }
    result
}
