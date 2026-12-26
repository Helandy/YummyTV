@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.data.videodownload

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import su.afk.yummy.tv.data.videodownload.repository.VideoExportFiles

internal class IosVideoExportFiles : VideoExportFiles {
    override fun select(uri: String, previousUri: String): String = fallbackName(uri)

    override fun fallbackName(uri: String): String {
        val path = IosVideoDownloadPaths.resolveLocalPath(uri).trimEnd('/')
        return path.substringAfterLast('/').ifBlank { "Files" }
    }

    override suspend fun isDestinationWritable(uri: String): Boolean = withContext(Dispatchers.IO) {
        val url = resolveUrl(uri)
        val accessed = url.startAccessingSecurityScopedResource()
        try {
            val path = url.path ?: return@withContext false
            NSFileManager.defaultManager.isWritableFileAtPath(path)
        } finally {
            if (accessed) url.stopAccessingSecurityScopedResource()
        }
    }

    override suspend fun exportedFileExists(uri: String): Boolean = withContext(Dispatchers.IO) {
        val url = resolveUrl(uri)
        val accessed = url.startAccessingSecurityScopedResource()
        try {
            val path = url.path ?: return@withContext false
            NSFileManager.defaultManager.fileExistsAtPath(path)
        } finally {
            if (accessed) url.stopAccessingSecurityScopedResource()
        }
    }

    private fun resolveUrl(uri: String): NSURL =
        if (uri.startsWith("file://")) {
            NSURL.URLWithString(uri) ?: NSURL.fileURLWithPath(uri.removePrefix("file://"))
        } else {
            NSURL.fileURLWithPath(uri)
        }
}
