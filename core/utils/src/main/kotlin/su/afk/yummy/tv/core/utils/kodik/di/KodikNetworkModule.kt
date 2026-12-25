package su.afk.yummy.tv.core.utils.kodik.di

import android.content.Context
import coil3.disk.DiskCache
import coil3.disk.directory

internal object KodikNetworkModule {

    /**
     * Отдельный маленький disk cache только для Kodik-превью серий: свой лимит, не зависящий
     * от пользовательской настройки общего кэша картинок (см. CoilImageLoaderInstaller).
     */

    fun provideKodikThumbnailDiskCache(context: Context): DiskCache =
        DiskCache.Builder()
            .directory(context.cacheDir.resolve(THUMBNAIL_CACHE_DIR_NAME))
            .maxSizeBytes(THUMBNAIL_DISK_CACHE_BYTES)
            .build()

    private const val THUMBNAIL_CACHE_DIR_NAME = "kodik_thumbnail_cache"
    private const val THUMBNAIL_DISK_CACHE_BYTES = 15L * 1024 * 1024
}
