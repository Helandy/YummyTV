@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package su.afk.yummy.tv.data.library.repository

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.posix.memcpy
import su.afk.yummy.tv.data.library.utils.formatShikimoriJsonAnimeList
import su.afk.yummy.tv.data.library.utils.parseExternalListBytes
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException
import su.afk.yummy.tv.domain.library.model.ParsedExternalList
import su.afk.yummy.tv.domain.library.utils.MAX_IMPORT_RAW_BYTES
import su.afk.yummy.tv.domain.library.utils.formatMalXmlAnimeList

internal class IosAnimeListFiles : AnimeListFiles {
    override suspend fun parseExternalListUri(uriString: String): ParsedExternalList = withContext(Dispatchers.IO) {
        val url = resolveUrl(uriString)
        val accessed = url.startAccessingSecurityScopedResource()
        try {
            val path = url.path
            if (path != null) {
                val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
                val sizeNumber = attrs?.get(NSFileSize) as? NSNumber
                if (sizeNumber != null && sizeNumber.longLongValue > MAX_IMPORT_RAW_BYTES.toLong()) {
                    throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
                }
            }
            val data = NSData.dataWithContentsOfURL(url)
                ?: throw ExternalListParseException(ExternalListParseError.EMPTY_FILE)
            val length = data.length.toInt()
            if (length > MAX_IMPORT_RAW_BYTES) {
                throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
            }
            val bytes = data.toByteArray()
            parseExternalListBytes(bytes)
        } finally {
            if (accessed) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    }

    override fun formatExternalList(
        format: ExternalListFormat,
        userName: String,
        entries: List<ExternalListEntry>,
    ): String = when (format) {
        ExternalListFormat.MAL_XML -> formatMalXmlAnimeList(userName = userName, entries = entries)
        ExternalListFormat.SHIKIMORI_JSON -> formatShikimoriJsonAnimeList(entries)
    }

    override suspend fun writeExportToUri(
        uriString: String,
        content: String,
    ) {
        withContext(Dispatchers.IO) {
            val url = resolveUrl(uriString)
            val parentUrl = url.URLByDeletingLastPathComponent
            val accessedParent = parentUrl?.startAccessingSecurityScopedResource() ?: false
            val accessedSelf = url.startAccessingSecurityScopedResource()
            try {
                val data = content.toUtf8Data()
                val written = data.writeToURL(url, atomically = true)
                check(written) { "Failed to write export file to $uriString" }
            } finally {
                if (accessedSelf) url.stopAccessingSecurityScopedResource()
                if (accessedParent) parentUrl?.stopAccessingSecurityScopedResource()
            }
        }
    }

    override suspend fun saveExportToStorage(
        fileName: String,
        mimeType: String,
        content: String,
    ): String = withContext(Dispatchers.IO) {
        val fm = NSFileManager.defaultManager
        val docsUrl = fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL
            ?: error("Documents directory unavailable")
        val exportsDir = docsUrl.URLByAppendingPathComponent("exports", isDirectory = true)
            ?: error("Failed to resolve exports directory")
        fm.createDirectoryAtURL(exportsDir, withIntermediateDirectories = true, attributes = null, error = null)
        val safeName = sanitizeFileName(fileName)
        val targetUrl = exportsDir.URLByAppendingPathComponent(safeName)
            ?: error("Failed to resolve export target URL")
        val written = content.toUtf8Data().writeToURL(targetUrl, atomically = true)
        check(written) { "Failed to save export file" }
        targetUrl.path ?: targetUrl.absoluteString ?: safeName
    }

    override suspend fun createShareUri(
        fileName: String,
        content: String,
    ): String = withContext(Dispatchers.IO) {
        val fm = NSFileManager.defaultManager
        val tempRoot = NSURL.fileURLWithPath(NSTemporaryDirectory(), isDirectory = true)
        val shareDir = tempRoot.URLByAppendingPathComponent("yummytv-list-exports", isDirectory = true)
            ?: error("Failed to resolve share directory")
        fm.createDirectoryAtURL(shareDir, withIntermediateDirectories = true, attributes = null, error = null)
        val safeName = sanitizeFileName(fileName)
        val targetUrl = shareDir.URLByAppendingPathComponent(safeName)
            ?: error("Failed to resolve share target URL")
        val written = content.toUtf8Data().writeToURL(targetUrl, atomically = true)
        check(written) { "Failed to create share export file" }
        targetUrl.absoluteString ?: error("Share URL missing")
    }

    private fun resolveUrl(uriString: String): NSURL = if (uriString.startsWith("file://")) {
        NSURL.URLWithString(uriString) ?: NSURL.fileURLWithPath(uriString.removePrefix("file://"))
    } else {
        NSURL.fileURLWithPath(uriString)
    }

    private fun sanitizeFileName(fileName: String): String {
        val lastSegment = fileName.substringAfterLast('/').substringAfterLast('\\')
        return lastSegment.ifBlank { "yummytv-list-export.xml" }
    }

    private fun String.toUtf8Data(): NSData {
        val bytes = encodeToByteArray()
        if (bytes.isEmpty()) return NSData()
        return bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
    }

    private fun NSData.toByteArray(): ByteArray {
        val size = length.toInt()
        if (size == 0) return ByteArray(0)
        val result = ByteArray(size)
        val src = bytes ?: return ByteArray(0)
        result.usePinned { pinned ->
            memcpy(pinned.addressOf(0), src, length)
        }
        return result
    }
}
