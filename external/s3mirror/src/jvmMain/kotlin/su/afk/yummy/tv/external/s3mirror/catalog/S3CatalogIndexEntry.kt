package su.afk.yummy.tv.external.s3mirror.catalog

internal data class S3CatalogIndexEntry(
    val animeId: Int,
    val title: String,
    val localizedTitles: Map<String, String> = emptyMap(),
    val searchHaystack: String,
    val posterId: Long?,
    val year: Int?,
    val season: Int?,
    val minAge: Int?,
    val rating: Double?,
    val ratingCounters: Long?,
    val views: Long?,
    val genres: Set<String>,
    val types: Set<String>,
    val statuses: Set<String>,
    val studios: Set<String>,
    val directors: Set<String>,
)
