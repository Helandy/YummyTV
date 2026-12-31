package su.afk.yummy.tv.feature.player.extractor.common

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSISOLatin1StringEncoding
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSWindowsCP1251StringEncoding
import platform.Foundation.create

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun ByteArray.decodeCharset(charsetName: String): String {
    if (isEmpty()) return ""
    val normalized = charsetName.trim().lowercase()
    if (normalized == "utf-8" || normalized == "utf8") {
        return decodeToString()
    }
    val nsEncoding = when (normalized) {
        "windows-1251", "cp1251", "x-cp1251" -> NSWindowsCP1251StringEncoding
        "iso-8859-1", "latin1" -> NSISOLatin1StringEncoding
        else -> NSUTF8StringEncoding
    }
    val data = usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
    }
    return NSString.create(data = data, encoding = nsEncoding)?.toString() ?: decodeToString()
}

internal actual fun resolveRelativeUrlPlatform(
    raw: String,
    baseUrl: String,
): String? {
    val base = NSURL.URLWithString(baseUrl) ?: return null
    return NSURL.URLWithString(raw, relativeToURL = base)?.absoluteURL?.absoluteString
}
