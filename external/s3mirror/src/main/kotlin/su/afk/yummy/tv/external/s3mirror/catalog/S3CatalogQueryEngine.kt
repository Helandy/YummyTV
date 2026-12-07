package su.afk.yummy.tv.external.s3mirror.catalog

import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchHit
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchQuery

internal object S3CatalogQueryEngine {

    private const val MAX_LIMIT = 100
    private val SEASONS = mapOf("winter" to 1, "spring" to 2, "summer" to 3, "fall" to 4, "autumn" to 4)

    fun filterAndSort(
        entries: List<S3CatalogIndexEntry>,
        query: StaticMirrorCatalogSearchQuery,
    ): List<StaticMirrorCatalogSearchHit> {
        val needle = query.q?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val reqGenres = normalizeTokens(query.genres)
        val exclGenres = normalizeTokens(query.excludeGenres)
        val reqStudios = normalizeTokens(query.studios)
        val reqDirectors = normalizeTokens(query.directors)
        val reqTypes = normalizeTokens(query.types)
        val reqStatuses = normalizeTokens(query.statuses)
        val reqSeasons = query.seasons
            .flatMap { it.split(',') }
            .mapNotNull { t -> t.trim().lowercase().let { SEASONS[it] ?: it.toIntOrNull() } }
            .toSet()
        val reqMinAges = query.minAges
            .flatMap { it.split(',') }
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

        val fromYear = query.fromYear
        val toYear = query.toYear
        val filtered = entries.filter { e ->
            if (needle != null && needle !in e.searchHaystack) return@filter false
            if (fromYear != null && (e.year == null || e.year < fromYear)) return@filter false
            if (toYear != null && (e.year == null || e.year > toYear)) return@filter false
            if (reqGenres.isNotEmpty() && !reqGenres.all { it in e.genres }) return@filter false
            if (exclGenres.isNotEmpty() && exclGenres.any { it in e.genres }) return@filter false
            if (reqStudios.isNotEmpty() && reqStudios.none { it in e.studios }) return@filter false
            if (reqDirectors.isNotEmpty() && reqDirectors.none { it in e.directors }) return@filter false
            if (reqTypes.isNotEmpty() && reqTypes.none { it in e.types }) return@filter false
            if (reqStatuses.isNotEmpty() && reqStatuses.none { it in e.statuses }) return@filter false
            if (reqSeasons.isNotEmpty() && (e.season == null || e.season !in reqSeasons)) return@filter false
            if (reqMinAges.isNotEmpty() && (e.minAge == null || e.minAge !in reqMinAges)) return@filter false
            true
        }

        val rawSort = query.sort.lowercase()
        val normalizedSort = when (rawSort) {
            "top", "rating_counters" -> "rating_counters"
            "", "id", "title", "rating", "views", "year", "random" -> rawSort.ifEmpty { "id" }
            else -> "id"
        }
        val forward = if (rawSort == "top") !query.sortForward else query.sortForward

        val lang = normalizeLanguage(query.language)
        val sorted = when (normalizedSort) {
            "random" -> filtered.shuffled()
            "rating" -> filtered.sortedWith(nullableComparator(forward, { it.rating }, { it.animeId }))
            "views" -> filtered.sortedWith(nullableComparator(forward, { it.views }, { it.animeId }))
            "rating_counters" -> filtered.sortedWith(nullableComparator(forward, { it.ratingCounters }, { it.animeId }))
            "year" -> filtered.sortedWith(nullableComparator(forward, { it.year }, { it.animeId }))
            "title" -> filtered.sortedWith(
                if (forward) {
                    compareBy<S3CatalogIndexEntry> { it.displayTitle(lang) }.thenBy { it.animeId }
                } else {
                    compareByDescending<S3CatalogIndexEntry> { it.displayTitle(lang) }.thenBy { it.animeId }
                },
            )

            else -> filtered.sortedWith(
                if (forward) compareBy { it.animeId } else compareByDescending { it.animeId },
            )
        }

        val offset = query.offset.coerceAtLeast(0)
        val limit = query.limit.coerceIn(1, MAX_LIMIT)
        return sorted.drop(offset).take(limit).map {
            StaticMirrorCatalogSearchHit(
                animeId = it.animeId,
                title = it.displayTitle(lang),
                posterId = it.posterId,
                rating = it.rating,
                year = it.year,
            )
        }
    }

    private fun normalizeLanguage(language: String?): String = when (
        val code = language.orEmpty().trim().lowercase().substringBefore('-').substringBefore('_')
    ) {
        "ua" -> "uk"
        "" -> "ru"
        else -> code
    }

    private fun S3CatalogIndexEntry.displayTitle(lang: String): String =
        if (lang == "ru") title else localizedTitles[lang]?.takeIf { it.isNotBlank() } ?: title

    private fun <T : Comparable<T>> nullableComparator(
        forward: Boolean,
        selector: (S3CatalogIndexEntry) -> T?,
        tieBreaker: (S3CatalogIndexEntry) -> Int,
    ): Comparator<S3CatalogIndexEntry> = Comparator { a, b ->
        val va = selector(a)
        val vb = selector(b)
        val cmp = when {
            va == null && vb == null -> 0
            va == null -> if (forward) -1 else 1
            vb == null -> if (forward) 1 else -1
            else -> if (forward) va.compareTo(vb) else vb.compareTo(va)
        }
        if (cmp != 0) cmp else tieBreaker(a).compareTo(tieBreaker(b))
    }

    private fun normalizeTokens(values: List<String>): List<String> =
        values.flatMap { it.split(',') }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
}
