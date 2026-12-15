package su.afk.yummy.tv.data.update.apk

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import su.afk.yummy.tv.domain.update.model.AppRelease
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class PrefetchedApk @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val metadata by lazy { context.getSharedPreferences("prefetched_update", Context.MODE_PRIVATE) }
    private val file get() = File(context.cacheDir, "update/prefetched.apk")
    val url: String? get() = metadata.getString("url", null)
    val version: String? get() = metadata.getString("version", null)

    // Метаданные привязаны к версии и ссылке, в том числе для постоянной резервной ссылки.
    @Synchronized
    fun select(release: AppRelease?): Boolean {
        val target = release?.apkUrl
        val name = release?.version
        if (url == target && version == name) return false
        file.delete()
        metadata.edit().clear()
            .putString("url", target)
            .putString("version", name)
            .putString("changelog", release?.changelog)
            .putBoolean("beta", release?.isPrerelease == true)
            .putInt("count", release?.updatesCount ?: 0)
            .commit()
        return true
    }

    @Synchronized
    fun release(): AppRelease? {
        if (!file.isFile) return null
        return AppRelease(
            version = version ?: return null,
            apkUrl = url ?: return null,
            changelog = metadata.getString("changelog", null).orEmpty(),
            isPrerelease = metadata.getBoolean("beta", false),
            updatesCount = metadata.getInt("count", 1),
        )
    }

    // Проверяем пакет до публикации, а контрольную сумму — при восстановлении из кеша.
    @Synchronized
    fun save(source: File, target: String, name: String): File {
        try {
            check(url == target && version == name)
            val info = context.packageManager.getPackageArchiveInfo(source.path, 0)
            check(info != null && info.packageName == context.packageName && info.versionName == name)
            val digest = source.sha256()
            check(source.renameTo(file))
            check(metadata.edit().putString("sha256", digest).commit())
            return file
        } finally {
            source.delete()
        }
    }

    @Synchronized
    fun restore(target: String, name: String): File? {
        if (url != target || version != name || !file.isFile) return null
        val expected = metadata.getString("sha256", null)
        if (expected != null && runCatching { file.sha256() }.getOrNull() == expected) return file
        file.delete()
        return null
    }

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
