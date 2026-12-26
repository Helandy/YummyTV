@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.ios.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.UIKit.UIDevice
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogExporter
import su.afk.yummy.tv.core.analytics.api.DiagnosticLogSink
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.ios.IosBuildInfo

/**
 * Кольцевое хранилище диагностических логов iOS в `Caches/yummytv_diagnostics.log`
 * с экспортом дампа для шаринга или сохранения в `Documents`.
 */
internal class IosDiagnosticLogStore : DiagnosticLogSink, DiagnosticLogExporter {

    private val fileSystem: FileSystem = FileSystem.SYSTEM
    private val inMemoryTail = ArrayDeque<String>(MAX_MEMORY_LINES)

    override fun write(tag: String, throwable: Throwable?, message: String) {
        val line = buildString {
            append(formatTimestamp(currentEpochMillis()))
            append(" [")
            append(tag)
            append("] ")
            append(message)
            if (throwable != null) {
                append('\n')
                append(throwable.stackTraceToString())
            }
        }
        if (inMemoryTail.size >= MAX_MEMORY_LINES) {
            inMemoryTail.removeFirst()
        }
        inMemoryTail.addLast(line)
        runCatching {
            val logPath = logFilePath()
            logPath.parent?.let { fileSystem.createDirectories(it) }
            val existing = if (fileSystem.exists(logPath)) {
                fileSystem.read(logPath) { readUtf8() }
            } else {
                ""
            }
            val combined = if (existing.isEmpty()) line else "$existing\n$line"
            val trimmed = if (combined.length > MAX_FILE_CHARS) {
                combined.takeLast(MAX_FILE_CHARS)
            } else {
                combined
            }
            fileSystem.write(logPath) {
                writeUtf8(trimmed)
            }
        }
    }

    override suspend fun prepareSharePath(): String = withContext(Dispatchers.IO) {
        val dir = cachesDir()
        val target = "$dir/yummytv-logs-${currentEpochMillis()}.txt".toPath()
        writeDump(target)
        target.toString()
    }

    override suspend fun saveToDocuments(): String = withContext(Dispatchers.IO) {
        val dir = documentsDir()
        val target = "$dir/yummytv-logs-${currentEpochMillis()}.txt".toPath()
        writeDump(target)
        target.toString()
    }

    private fun writeDump(target: Path) {
        target.parent?.let { fileSystem.createDirectories(it) }
        val logPath = logFilePath()
        val body = if (fileSystem.exists(logPath)) {
            runCatching { fileSystem.read(logPath) { readUtf8() } }.getOrDefault("")
        } else {
            inMemoryTail.joinToString(separator = "\n")
        }
        val device = UIDevice.currentDevice
        val header = buildString {
            appendLine("YummyTV iOS Diagnostics")
            appendLine("Version: ${IosBuildInfo.VERSION_NAME}")
            appendLine("Device: ${device.model} (${device.systemName} ${device.systemVersion})")
            appendLine("Generated: ${formatTimestamp(currentEpochMillis())}")
            appendLine("---")
        }
        fileSystem.write(target) {
            writeUtf8(header)
            writeUtf8(body.ifBlank { "(no diagnostic events recorded)" })
            writeUtf8("\n")
        }
    }

    private fun logFilePath(): Path = "${cachesDir()}/yummytv_diagnostics.log".toPath()

    private fun cachesDir(): String =
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSCachesDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )?.path ?: "/tmp"

    private fun documentsDir(): String =
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )?.path ?: cachesDir()

    private fun formatTimestamp(epochMillis: Long): String {
        val formatter = NSDateFormatter().apply {
            locale = NSLocale("en_US_POSIX")
            dateFormat = "yyyy-MM-dd HH:mm:ss.SSS"
        }
        return formatter.stringFromDate(
            NSDate.dateWithTimeIntervalSince1970(epochMillis.toDouble() / 1_000.0),
        )
    }

    private companion object {
        const val MAX_MEMORY_LINES = 500
        const val MAX_FILE_CHARS = 512 * 1024
    }
}
