package su.afk.yummy.tv.data.library.utils

import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ParsedExternalList
import su.afk.yummy.tv.domain.library.utils.MAX_IMPORT_DECOMPRESSED_BYTES
import su.afk.yummy.tv.domain.library.utils.decodeExternalListText
import su.afk.yummy.tv.domain.library.utils.detectExternalListFormat
import su.afk.yummy.tv.domain.library.utils.parseMalXmlAnimeList

/** Detects and parses MAL XML (including gzip) and Shikimori JSON from bounded input bytes. */
fun parseExternalListBytes(
    bytes: ByteArray,
    maxDecompressedBytes: Int = MAX_IMPORT_DECOMPRESSED_BYTES,
): ParsedExternalList {
    val text = bytes.decodeExternalListText(maxDecompressedBytes)
    return when (detectExternalListFormat(text)) {
        ExternalListFormat.MAL_XML -> parseMalXmlAnimeList(text)
        ExternalListFormat.SHIKIMORI_JSON -> parseShikimoriJsonAnimeList(text)
    }
}
