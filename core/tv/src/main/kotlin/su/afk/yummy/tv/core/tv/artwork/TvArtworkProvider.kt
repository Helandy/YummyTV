package su.afk.yummy.tv.core.tv.artwork

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/** Read-only provider for generated poster copies used by Android TV launchers. */
class TvArtworkProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String? = when (validatedName(uri)?.substringAfterLast('.')) {
        "jpg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> null
    }

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read-only")
        val file = resolveArtworkFile(uri)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun resolveArtworkFile(uri: Uri): File {
        val name = validatedName(uri) ?: throw FileNotFoundException("Invalid artwork")
        val ctx = context ?: throw FileNotFoundException("Provider unavailable")
        return File(File(ctx.noBackupFilesDir, TV_ARTWORK_DIR), name)
    }

    private fun validatedName(uri: Uri): String? = uri.pathSegments.singleOrNull()?.takeIf(ARTWORK_NAME::matches)

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val name = validatedName(uri) ?: return null
        val ctx = context ?: return null
        val file = File(File(ctx.noBackupFilesDir, TV_ARTWORK_DIR), name)
        if (!file.isFile) return null
        val columns = (projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
            .filter { it == OpenableColumns.DISPLAY_NAME || it == OpenableColumns.SIZE }
        val cursor = MatrixCursor(columns.toTypedArray(), 1)
        cursor.addRow(columns.map { if (it == OpenableColumns.DISPLAY_NAME) name else file.length() })
        return cursor
    }
    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = throw UnsupportedOperationException("Read-only")
    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Read-only")
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Read-only")
}
