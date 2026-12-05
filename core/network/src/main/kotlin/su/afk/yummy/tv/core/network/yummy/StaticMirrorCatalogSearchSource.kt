package su.afk.yummy.tv.core.network.yummy

/** Параметры локального поиска по компактному индексу каталога из S3/CDN-зеркала (`catalog/search-index.json`). */
data class StaticMirrorCatalogSearchQuery(
    val q: String? = null,
    val genres: List<String> = emptyList(),
    val excludeGenres: List<String> = emptyList(),
    val studios: List<String> = emptyList(),
    val directors: List<String> = emptyList(),
    val types: List<String> = emptyList(),
    val statuses: List<String> = emptyList(),
    val seasons: List<String> = emptyList(),
    val minAges: List<String> = emptyList(),
    val fromYear: Int? = null,
    val toYear: Int? = null,
    val sort: String = "id",
    val sortForward: Boolean = true,
    val limit: Int = 20,
    val offset: Int = 0,
    val language: String? = null,
)

/** Минимальная карточка результата поиска по статическому индексу (без `description`). */
data class StaticMirrorCatalogSearchHit(
    val animeId: Int,
    val title: String,
    val posterId: Long?,
    val rating: Double?,
    val year: Int?,
)

/**
 * Опциональный источник клиентского поиска по каталогу из S3/CDN-зеркала (`catalog/search-index.json`).
 * Реализуется модулем `:external:s3mirror`; если модуль отключён, набор источников в Hilt пуст.
 */
interface StaticMirrorCatalogSearchSource {
    val lastUpdatedAtSec: Long? get() = null

    suspend fun search(query: StaticMirrorCatalogSearchQuery): List<StaticMirrorCatalogSearchHit>?
}
