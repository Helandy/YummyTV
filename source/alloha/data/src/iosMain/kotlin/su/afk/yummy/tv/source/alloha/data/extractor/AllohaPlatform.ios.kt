package su.afk.yummy.tv.source.alloha.data.extractor

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone

@OptIn(ExperimentalForeignApi::class)
internal actual fun allohaSha256Hex(input: String): String {
    val bytes = input.encodeToByteArray()
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    bytes.usePinned { inputPinned ->
        digest.usePinned { digestPinned ->
            CC_SHA256(
                if (bytes.isEmpty()) null else inputPinned.addressOf(0),
                bytes.size.toUInt(),
                digestPinned.addressOf(0).reinterpret(),
            )
        }
    }
    val hexChars = "0123456789abcdef"
    val out = CharArray(digest.size * 2)
    for (i in digest.indices) {
        val v = digest[i].toInt() and 0xFF
        out[i * 2] = hexChars[v ushr 4]
        out[i * 2 + 1] = hexChars[v and 0x0F]
    }
    return out.concatToString()
}

internal actual fun allohaDefaultTimeZoneId(): String = NSTimeZone.localTimeZone.name

internal actual fun allohaAvailableProcessors(): Int =
    NSProcessInfo.processInfo.processorCount.toInt().coerceAtLeast(1)
