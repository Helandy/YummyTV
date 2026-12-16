package su.afk.yummy.tv.core.utils.system

/** Размер одной верхнеуровневой папки (или файла) кэша приложения. */
data class CacheStorageEntry(
    /** Имя папки/файла (например `image_cache`); по нему UI подбирает подпись. */
    val id: String,
    val sizeBytes: Long,
)
