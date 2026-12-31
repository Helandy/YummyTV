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
        val filter = buildFilter(query)
        val filtered = entries.filter { filter.matches(it) }
        val lang = normalizeLanguage(query.language)
        val sorted = sortEntries(filtered, query, lang)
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

    private data class NormalizedCatalogFilter(
        val needle: String?,
        val fromYear: Int?,
        val toYear: Int?,
        val reqGenres: List<String>,
        val exclGenres: List<String>,
        val reqStudios: List<String>,
        val reqDirectors: List<String>,
        val reqTypes: List<String>,
        val reqStatuses: List<String>,
        val reqSeasons: Set<Int>,
        val reqMinAges: Set<Int>,
    ) {
        fun matches(e: S3CatalogIndexEntry): Boolean = matchesTextAndYear(e) && matchesTaxonomy(e) && matchesMetadata(e)

        private fun matchesTextAndYear(e: S3CatalogIndexEntry): Boolean {
            if (needle != null && needle !in e.searchHaystack) return false
            if (fromYear != null && (e.year == null || e.year < fromYear)) return false
            if (toYear != null && (e.year == null || e.year > toYear)) return false
            return true
        }

        private fun matchesTaxonomy(e: S3CatalogIndexEntry): Boolean {
            if (reqGenres.isNotEmpty() && !reqGenres.all { it in e.genres }) return false
            if (exclGenres.isNotEmpty() && exclGenres.any { it in e.genres }) return false
            if (reqStudios.isNotEmpty() && reqStudios.none { it in e.studios }) return false
            if (reqDirectors.isNotEmpty() && reqDirectors.none { it in e.directors }) return false
            return true
        }

        private fun matchesMetadata(e: S3CatalogIndexEntry): Boolean {
            if (reqTypes.isNotEmpty() && reqTypes.none { it in e.types }) return false
            if (reqStatuses.isNotEmpty() && reqStatuses.none { it in e.statuses }) return false
            if (reqSeasons.isNotEmpty() && (e.season == null || e.season !in reqSeasons)) return false
            if (reqMinAges.isNotEmpty() && (e.minAge == null || e.minAge !in reqMinAges)) return false
            return true
        }
    }

    private fun buildFilter(query: StaticMirrorCatalogSearchQuery): NormalizedCatalogFilter = NormalizedCatalogFilter(
        needle = query.q?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
        fromYear = query.fromYear,
        toYear = query.toYear,
        reqGenres = normalizeTokens(query.genres),
        exclGenres = normalizeTokens(query.excludeGenres),
        reqStudios = normalizeTokens(query.studios),
        reqDirectors = normalizeTokens(query.directors),
        reqTypes = normalizeTokens(query.types),
        reqStatuses = normalizeTokens(query.statuses),
        reqSeasons = query.seasons
            .flatMap { it.split(',') }
            .mapNotNull { t -> t.trim().lowercase().let { SEASONS[it] ?: it.toIntOrNull() } }
            .toSet(),
        reqMinAges = query.minAges
            .flatMap { it.split(',') }
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet(),
    )

    private fun sortEntries(
        filtered: List<S3CatalogIndexEntry>,
        query: StaticMirrorCatalogSearchQuery,
        lang: String,
    ): List<S3CatalogIndexEntry> {
        val rawSort = query.sort.lowercase()
        val normalizedSort = when (rawSort) {
            "top", "rating_counters" -> "rating_counters"
            "", "id", "title", "rating", "views", "year", "random" -> rawSort.ifEmpty { "id" }
            else -> "id"
        }
        val forward = if (rawSort == "top") !query.sortForward else query.sortForward
        return when (normalizedSort) {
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
