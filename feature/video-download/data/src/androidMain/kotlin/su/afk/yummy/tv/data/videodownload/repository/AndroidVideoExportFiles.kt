package su.afk.yummy.tv.data.videodownload.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.data.videodownload.R
import su.afk.yummy.tv.data.videodownload.utils.treeDocumentUri
import su.afk.yummy.tv.data.videodownload.worker.VideoExportAnalytics
import su.afk.yummy.tv.data.videodownload.worker.logDownloadWarning

internal class AndroidVideoExportFiles(
    private val context: Context,
    private val analytics: VideoExportAnalytics,
    private val analyticsTracker: AnalyticsTracker,
) : VideoExportFiles {
    override fun select(uri: String, previousUri: String): String {
        val parsedUri = Uri.parse(uri)
        // Права берём до запроса метаданных: временный грант из пикера живёт только до перезапуска
        context.contentResolver.takePersistableUriPermission(
            parsedUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        val metadata = runCatching { readDirectoryMetadata(parsedUri) }
            .onFailure { throwable ->
                analyticsTracker.logDownloadWarning(throwable) { "Failed to read export directory metadata" }
            }
            .getOrNull()
        if (metadata == null || !metadata.supportsCreate) {
            releasePersistablePermission(parsedUri)
            analytics.reportDirectoryRejected(
                reason = if (metadata == null) REASON_UNREADABLE else REASON_READ_ONLY,
            )
            error(context.getString(R.string.video_export_error_directory_read_only))
        }
        if (previousUri.isNotBlank() && previousUri != uri) {
            releasePersistablePermission(Uri.parse(previousUri))
        }
        val name = metadata.displayName.ifBlank { uri.toDirectoryFallbackName() }
        return name
    }

    /** Метаданные читаются по document-URI папки: по tree-URI провайдер запрос не поддерживает. */
    private fun readDirectoryMetadata(treeUri: Uri): DirectoryMetadata? =
        context.contentResolver.query(
            treeUri.treeDocumentUri(),
            arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_FLAGS,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIndex =
                cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val flagsIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_FLAGS)
            val flags = cursor.getLong(flagsIndex)
            DirectoryMetadata(
                displayName = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else "",
                supportsCreate = flags and
                    DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE.toLong() != 0L,
            )
        }

    override suspend fun isDestinationWritable(uri: String): Boolean {
        if (uri.isBlank()) return false
        val parsedUri = Uri.parse(uri)
        val hasPersistedWrite = context.contentResolver.persistedUriPermissions
            .any { it.uri == parsedUri && it.isWritePermission }
        return hasPersistedWrite && runCatching { readDirectoryMetadata(parsedUri) }
            .getOrNull()
            ?.supportsCreate == true
        // Носитель могли извлечь, папку — удалить: проверяем, что каталог ещё отвечает
    }

    override suspend fun exportedFileExists(uri: String): Boolean {
        return uri.isNotBlank() && runCatching {
            context.contentResolver.query(
                Uri.parse(uri),
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                null,
                null,
                null,
            )?.use { cursor -> cursor.moveToFirst() }
        }.getOrNull() == true
    }

    private fun releasePersistablePermission(uri: Uri) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    private data class DirectoryMetadata(
        val displayName: String,
        val supportsCreate: Boolean,
    )

    override fun fallbackName(uri: String) = uri.toDirectoryFallbackName()

    private fun String.toDirectoryFallbackName(): String =
        Uri.decode(substringAfterLast('/')).ifBlank {
            context.getString(R.string.video_export_selected_directory)
        }

    private companion object {
        const val REASON_READ_ONLY = "read_only"
        const val REASON_UNREADABLE = "unreadable"
    }
}
