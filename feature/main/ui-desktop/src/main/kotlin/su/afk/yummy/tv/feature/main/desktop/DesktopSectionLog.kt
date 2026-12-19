package su.afk.yummy.tv.feature.main.desktop

import java.nio.file.StandardOpenOption
import java.nio.file.Files
import java.io.File
import java.net.URI
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bounded session diagnostics. Only root section names are recorded, never titles or credentials. */
internal class DesktopSectionLog {
    private val entries = ArrayDeque<String>()

    fun record(section: String) {
        if (entries.size == 500) entries.removeFirst()
        entries.addLast("${Instant.now()} $section")
    }

    fun clear() = entries.clear()

    suspend fun save(uri: String) {
        val snapshot = entries.joinToString("\n")
        withContext(Dispatchers.IO) { Files.writeString(File(URI(uri)).toPath(), snapshot, StandardOpenOption.CREATE_NEW) }
    }
}
