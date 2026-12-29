@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.data.videodownload

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

internal object IosVideoDownloadPaths {
    private val fileSystem: FileSystem = FileSystem.SYSTEM

    fun rootDirectory(): Path {
        val fm = NSFileManager.defaultManager
        val docsUrl = fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL
            ?: error("iOS Documents directory unavailable")
        val downloadsUrl = docsUrl.URLByAppendingPathComponent("video_downloads", isDirectory = true)
            ?: error("Failed to resolve video_downloads directory")
        fm.createDirectoryAtURL(downloadsUrl, withIntermediateDirectories = true, attributes = null, error = null)
        downloadsUrl.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
        val path = downloadsUrl.path ?: error("video_downloads path unavailable")
        return path.toPath()
    }

    fun itemDirectory(cacheKey: String): Path {
        val dir = rootDirectory() / sanitizeKey(cacheKey)
        fileSystem.createDirectories(dir)
        return dir
    }

    fun removeCachedResources(cacheKey: String) {
        runCatching {
            val dir = rootDirectory() / sanitizeKey(cacheKey)
            if (fileSystem.exists(dir)) {
                fileSystem.deleteRecursively(dir)
            }
        }
    }

    fun resolveLocalPath(uriOrPath: String): String {
        val rawPath = if (uriOrPath.startsWith("file://")) {
            NSURL.URLWithString(uriOrPath)?.path ?: uriOrPath.removePrefix("file://")
        } else {
            uriOrPath
        }
        val fm = NSFileManager.defaultManager
        if (fm.fileExistsAtPath(rawPath)) return rawPath
        val markerIdx = rawPath.indexOf(VIDEO_DOWNLOADS_MARKER)
        if (markerIdx >= 0) {
            val relativeSuffix = rawPath.substring(markerIdx + VIDEO_DOWNLOADS_MARKER.length)
            val reanchored = "${rootDirectory()}/$relativeSuffix"
            if (fm.fileExistsAtPath(reanchored)) return reanchored
        }
        return rawPath
    }

    fun toFileUri(path: Path): String =
        NSURL.fileURLWithPath(path.toString()).absoluteString ?: "file://$path"

    private const val VIDEO_DOWNLOADS_MARKER = "/Documents/video_downloads/"

    private fun sanitizeKey(raw: String): String {
        val cleaned = raw.map { ch ->
            if (ch.isLetterOrDigit() || ch == '-' || ch == '_') ch else '_'
        }.joinToString("").take(80)
        return cleaned.ifBlank { "download_${raw.hashCode().toUInt()}" }
    }
}
