package su.afk.yummy.tv.domain.library.utils

import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException

/** Максимальный размер входного файла до распаковки (10 МБ). */
const val MAX_IMPORT_RAW_BYTES = 10 * 1024 * 1024

/** Максимальный размер входного файла после распаковки GZIP (20 МБ, защита от zip-бомб). */
const val MAX_IMPORT_DECOMPRESSED_BYTES = 20 * 1024 * 1024

private const val GZIP_MAGIC_FIRST = 0x1F
private const val GZIP_MAGIC_SECOND = 0x8B
private const val UTF8_BOM = '\uFEFF'

/**
 * Распаковывает входной массив (если это GZIP — стандартный `.xml.gz` экспорта MyAnimeList),
 * декодирует UTF-8 и снимает BOM, соблюдая лимит [maxDecompressedBytes].
 */
fun ByteArray.decodeExternalListText(
    maxDecompressedBytes: Int = MAX_IMPORT_DECOMPRESSED_BYTES,
): String {
    if (isEmpty()) {
        throw ExternalListParseException(ExternalListParseError.EMPTY_FILE)
    }
    val rawBytes = if (isGzipCompressed()) {
        gunzipBounded(maxDecompressedBytes)
    } else {
        if (size > maxDecompressedBytes) {
            throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
        }
        this
    }
    if (rawBytes.isEmpty()) {
        throw ExternalListParseException(ExternalListParseError.EMPTY_FILE)
    }
    val decoded = rawBytes.decodeToString().trimStart(UTF8_BOM)
    if (decoded.isBlank()) {
        throw ExternalListParseException(ExternalListParseError.EMPTY_FILE)
    }
    return decoded
}

/** Определяет формат внешнего списка по первому значимому символу содержимого. */
fun detectExternalListFormat(content: String): ExternalListFormat {
    val firstChar = content.firstOrNull { !it.isWhitespace() && it != UTF8_BOM }
        ?: throw ExternalListParseException(ExternalListParseError.EMPTY_FILE)
    return when (firstChar) {
        '<' -> ExternalListFormat.MAL_XML
        '[' -> ExternalListFormat.SHIKIMORI_JSON
        else -> throw ExternalListParseException(ExternalListParseError.UNSUPPORTED_FORMAT)
    }
}

private fun ByteArray.isGzipCompressed(): Boolean =
    size >= 2 &&
        (this[0].toInt() and 0xFF) == GZIP_MAGIC_FIRST &&
        (this[1].toInt() and 0xFF) == GZIP_MAGIC_SECOND

internal expect fun ByteArray.gunzipBounded(maxBytes: Int): ByteArray
