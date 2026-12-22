package su.afk.yummy.tv.core.utils.system

/** Снимок дискового кэша приложения: записи по убыванию размера и суммарный размер. */
data class CacheStorageReport(
    val entries: List<CacheStorageEntry>,
    val totalBytes: Long,
)
