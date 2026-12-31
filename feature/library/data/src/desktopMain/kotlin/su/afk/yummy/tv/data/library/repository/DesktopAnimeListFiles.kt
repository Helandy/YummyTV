package su.afk.yummy.tv.data.library.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.data.library.utils.formatShikimoriJsonAnimeList
import su.afk.yummy.tv.data.library.utils.parseExternalListBytes
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException
import su.afk.yummy.tv.domain.library.model.ParsedExternalList
import su.afk.yummy.tv.domain.library.utils.MAX_IMPORT_RAW_BYTES
import su.afk.yummy.tv.domain.library.utils.formatMalXmlAnimeList
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.URI
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

internal class DesktopAnimeListFiles : AnimeListFiles {
    override suspend fun parseExternalListUri(uriString: String): ParsedExternalList = withContext(Dispatchers.IO) {
        val path = uriPath(uriString)
        val bytes = Files.newInputStream(path).use { it.readBytesBounded(MAX_IMPORT_RAW_BYTES) }
        parseExternalListBytes(bytes)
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
            val path = uriPath(uriString)
            path.parent?.let { parent -> Files.createDirectories(parent) }
            Files.writeString(path, content, StandardCharsets.UTF_8)
        }
    }

    override suspend fun saveExportToStorage(
        fileName: String,
        mimeType: String,
        content: String,
    ): String = withContext(Dispatchers.IO) {
        val downloads = Paths.get(System.getProperty("user.home"), "Downloads")
        Files.createDirectories(downloads)
        val target = safeChild(downloads, fileName)
        Files.writeString(target, content, StandardCharsets.UTF_8)
        target.toAbsolutePath().toString()
    }

    override suspend fun createShareUri(
        fileName: String,
        content: String,
    ): String = withContext(Dispatchers.IO) {
        val shareDirectory = Paths.get(System.getProperty("java.io.tmpdir"), "yummytv-list-exports")
        Files.createDirectories(shareDirectory)
        val target = safeChild(shareDirectory, fileName)
        Files.writeString(target, content, StandardCharsets.UTF_8)
        target.toUri().toASCIIString()
    }

    private fun uriPath(uriString: String): Path {
        val uri = runCatching { URI(uriString) }.getOrElse { return Paths.get(uriString) }
        return if (uri.scheme == null) Paths.get(uriString) else Paths.get(uri)
    }

    private fun safeChild(
        directory: Path,
        fileName: String,
    ): Path {
        val child = directory.resolve(File(fileName).name).normalize()
        require(child.parent == directory.normalize()) { "Invalid export file name" }
        return child
    }

    private fun InputStream.readBytesBounded(maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(IO_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private companion object {
        const val IO_BUFFER_SIZE = 8 * 1024
    }
}
