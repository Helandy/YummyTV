package su.afk.yummy.tv.feature.main.ui.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.time.Instant

/** Bounded session diagnostics. Only root section names are recorded, never titles or credentials. */
internal class DesktopSectionLog {
    private val entries = ArrayDeque<String>()

    fun record(section: String) {
        if (entries.size == 500) entries.removeFirst()
        entries.addLast("${Instant.now()} $section")
    }

    fun clear() = entries.clear()

    private fun snapshot() = buildString {
        appendLine("YummyTV · ${System.getProperty("os.name")} · JVM ${Runtime.version()}")
        val runtime = Runtime.getRuntime()
        appendLine("Heap ${runtime.totalMemory() - runtime.freeMemory()} / ${runtime.maxMemory()}")
        entries.forEach { appendLine(it) }
    }

    suspend fun shareUri(): String {
        val text = snapshot()
        return withContext(Dispatchers.IO) {
            val file = Files.createTempFile("YummyTV-", ".log")
            file.toFile().deleteOnExit()
            Files.writeString(file, text).toUri().toString()
        }
    }

    suspend fun save(uri: String) {
        val snapshot = snapshot()
        withContext(Dispatchers.IO) {
            Files.writeString(File(URI(uri)).toPath(), snapshot, StandardOpenOption.CREATE_NEW)
        }
    }
}
