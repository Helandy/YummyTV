package su.afk.yummy.tv.data.update.apk

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.util.cio.writeChannel
import io.ktor.utils.io.copyAndClose
import su.afk.yummy.tv.data.update.R
import java.io.File
import java.io.IOException

internal class AndroidApkFiles(private val context: Context) {
    private val directory get() = File(context.cacheDir, UPDATE_DIR_NAME)
    private val apkFile get() = File(directory, APK_FILE_NAME)
    private val partFile get() = File(directory, PART_FILE_NAME)

    fun repository(
        httpClient: HttpClient,
        installer: ApkInstallerImpl,
    ) = ApkTransferRepository(
        httpClient = httpClient,
        prepare = {
            directory.mkdirs()
            apkFile.delete()
            partFile.delete()
        },
        write = { it.copyAndClose(partFile.writeChannel()) },
        finish = {
            if (!partFile.isZipArchive()) throw IOException(context.getString(R.string.update_download_error_not_apk))
            if (!partFile.renameTo(apkFile)) throw IOException(context.getString(R.string.update_download_error_save))
            apkFile.absolutePath
        },
        cleanup = { partFile.delete() },
        httpError = { context.getString(R.string.update_download_error_http, it) },
        incomplete = { written, expected ->
            context.getString(R.string.update_download_error_incomplete, written, expected)
        },
        installer = installer::install,
    )

    private fun File.isZipArchive(): Boolean = inputStream().use { input ->
        val header = ByteArray(ZIP_MAGIC.size)
        input.read(header) == header.size && header.contentEquals(ZIP_MAGIC)
    }

    private companion object {
        const val UPDATE_DIR_NAME = "update"
        const val APK_FILE_NAME = "update.apk"
        const val PART_FILE_NAME = "update.apk.part"
        val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    }
}
