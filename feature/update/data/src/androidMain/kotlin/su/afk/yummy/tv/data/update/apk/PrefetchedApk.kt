package su.afk.yummy.tv.data.update.apk

import android.content.Context
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.data.update.utils.matchesReleaseVersion
import su.afk.yummy.tv.domain.update.model.AppRelease
import java.io.File
import java.security.MessageDigest

private const val TAG = "PrefetchedApk"

internal class PrefetchedApk(
    private val context: Context,
    private val analyticsTracker: AnalyticsTracker,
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
    fun save(
        source: File,
        target: String,
        name: String,
    ): File {
        try {
            check(url == target && version == name) { "Prefetch target changed before save" }
            val info = context.packageManager.getPackageArchiveInfo(source.path, 0)
            if (info == null || info.packageName != context.packageName ||
                !matchesReleaseVersion(info.versionName, name)
            ) {
                analyticsTracker.log(TAG) {
                    "Отклонён скачанный APK: package=${info?.packageName} (ожидался ${context.packageName}), " +
                        "versionName=${info?.versionName} (ожидалась $name)"
                }
                error("Downloaded APK does not match expected package or version")
            }
            val digest = source.sha256()
            check(source.renameTo(file)) { "Failed to move prefetched APK" }
            check(metadata.edit().putString("sha256", digest).putBoolean("failed", false).commit())
            return file
        } finally {
            source.delete()
        }
    }

    @Synchronized
    fun markFailed(
        target: String,
        name: String,
    ) {
        if (url != target || version != name) return
        metadata.edit().putBoolean("failed", true).commit()
    }

    @Synchronized
    fun isFailed(
        target: String,
        name: String,
    ): Boolean = url == target && version == name && metadata.getBoolean("failed", false)

    @Synchronized
    fun restore(
        target: String,
        name: String,
    ): File? {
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
