@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.ios.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileType
import platform.Foundation.NSFileTypeDirectory
import platform.Foundation.NSNumber
import platform.Foundation.NSUserDomainMask
import su.afk.yummy.tv.core.utils.system.CacheStorageEntry
import su.afk.yummy.tv.core.utils.system.CacheStorageReport
import su.afk.yummy.tv.core.utils.system.StorageInspector

/**
 * Считает размеры верхнеуровневых записей в каталогах `Caches` и `Documents` iOS-приложения.
 */
internal class IosStorageInspector : StorageInspector {

    override suspend fun inspect(): CacheStorageReport = withContext(Dispatchers.IO) {
        val fm = NSFileManager.defaultManager
        val roots = listOfNotNull(
            directoryPath(fm, NSCachesDirectory),
            directoryPath(fm, NSDocumentDirectory),
        )
        val seenPaths = HashSet<String>()
        val entries = buildList {
            for (root in roots) {
                val children = fm.contentsOfDirectoryAtPath(root, error = null) ?: continue
                for (childObj in children) {
                    val name = childObj as? String ?: continue
                    val fullPath = "$root/$name"
                    if (!seenPaths.add(fullPath)) continue
                    val size = calculateSizeRecursive(fm, fullPath)
                    if (size > 0L) {
                        add(CacheStorageEntry(id = name, sizeBytes = size))
                    }
                }
            }
        }.sortedByDescending { it.sizeBytes }

        CacheStorageReport(
            entries = entries,
            totalBytes = entries.sumOf { it.sizeBytes },
        )
    }

    private fun directoryPath(fm: NSFileManager, directory: ULong): String? =
        fm.URLForDirectory(
            directory = directory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )?.path

    private fun calculateSizeRecursive(fm: NSFileManager, path: String): Long {
        val attrs = fm.attributesOfItemAtPath(path, error = null) ?: return 0L
        val fileType = attrs[NSFileType] as? String
        if (fileType != NSFileTypeDirectory) {
            return (attrs[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
        }
        val enumerator = fm.enumeratorAtPath(path) ?: return 0L
        var total = 0L
        while (true) {
            val rel = enumerator.nextObject() as? String ?: break
            val childPath = "$path/$rel"
            val childAttrs = fm.attributesOfItemAtPath(childPath, error = null) ?: continue
            if ((childAttrs[NSFileType] as? String) == NSFileTypeDirectory) continue
            total += (childAttrs[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
        }
        return total
    }
}
