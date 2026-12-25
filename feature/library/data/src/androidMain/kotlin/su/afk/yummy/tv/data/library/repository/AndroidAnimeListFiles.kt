package su.afk.yummy.tv.data.library.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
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

internal class AndroidAnimeListFiles(private val context: Context) : AnimeListFiles {
    override suspend fun parseExternalListUri(uriString: String): ParsedExternalList =
        withContext(Dispatchers.IO) {
            val uri = uriString.toUri()
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open input stream for $uri")
            val bytes = input.use { readBytesBounded(it, MAX_IMPORT_RAW_BYTES) }
            parseExternalListBytes(bytes)
        }

    override fun formatExternalList(
        format: ExternalListFormat,
        userName: String,
        entries: List<ExternalListEntry>,
    ): String =
        when (format) {
            ExternalListFormat.MAL_XML -> formatMalXmlAnimeList(userName = userName, entries = entries)
            ExternalListFormat.SHIKIMORI_JSON -> formatShikimoriJsonAnimeList(entries)
        }

    override suspend fun writeExportToUri(uriString: String, content: String) =
        withContext(Dispatchers.IO) {
            val uri = uriString.toUri()
            val resolver = context.contentResolver
            val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: resolver.openOutputStream(uri)
                ?: throw IOException("Cannot open output stream for $uri")
            stream.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(content) }
        }

    override suspend fun saveExportToStorage(
        fileName: String,
        mimeType: String,
        content: String,
    ): String = withContext(Dispatchers.IO) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Cannot insert export into MediaStore Downloads")
            try {
                val output = resolver.openOutputStream(uri)
                    ?: throw IOException("Cannot open MediaStore output stream for $uri")
                output.use { it.write(bytes) }
            } catch (error: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw error
            }
            "${Environment.DIRECTORY_DOWNLOADS}/$fileName"
        } else {
            val dir = context.getExternalFilesDir(null)
                ?: throw IOException("External storage directory is unavailable")
            File(dir, fileName).also { it.writeBytes(bytes) }.absolutePath
        }
    }

    override suspend fun createShareUri(fileName: String, content: String): String =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, SHARE_EXPORT_DIR).apply {
                deleteRecursively()
                mkdirs()
            }
            val file = File(exportDir, fileName).also {
                it.writeText(content, Charsets.UTF_8)
            }
            // Переиспользуем единственный FileProvider приложения из AndroidManifest.xml:
            // исторически он зарегистрирован с authority `${applicationId}.logs` и путями из
            // `app/src/main/res/xml/log_file_paths.xml`, где отдельно объявлен подкаталог `list_exports/`.
            FileProvider.getUriForFile(context, "${context.packageName}$SHARE_PROVIDER_SUFFIX", file)
                .toString()
        }

    private companion object {
        const val SHARE_EXPORT_DIR = "list_exports"

        /** Общий `FileProvider` приложения (см. `AndroidManifest.xml` и `res/xml/log_file_paths.xml`). */
        const val SHARE_PROVIDER_SUFFIX = ".logs"
        const val IO_BUFFER_SIZE = 8 * 1024

        fun readBytesBounded(input: InputStream, maxBytes: Int): ByteArray {
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(IO_BUFFER_SIZE)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) {
                    throw ExternalListParseException(ExternalListParseError.FILE_TOO_LARGE)
                }
                output.write(buffer, 0, read)
            }
            return output.toByteArray()
        }
    }
}
