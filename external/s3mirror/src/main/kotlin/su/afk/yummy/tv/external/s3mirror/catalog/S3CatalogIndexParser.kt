package su.afk.yummy.tv.external.s3mirror.catalog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object S3CatalogIndexParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Serializable
    private data class RootDto(
        val items: List<ItemDto> = emptyList(),
    )

    @Serializable
    private data class ItemDto(
        val id: Int = 0,
        @SerialName("t") val title: String = "",
        @SerialName("ot") val otherTitles: List<String> = emptyList(),
        @SerialName("tr") val localizedTitles: Map<String, String> = emptyMap(),
        @SerialName("p") val posterId: Long? = null,
        @SerialName("y") val year: Int? = null,
        @SerialName("s") val season: Int? = null,
        @SerialName("ma") val minAge: Int? = null,
        @SerialName("r") val rating: Double? = null,
        @SerialName("rc") val ratingCounters: Long? = null,
        @SerialName("v") val views: Long? = null,
        @SerialName("g") val genres: List<String> = emptyList(),
        @SerialName("tp") val types: List<String> = emptyList(),
        @SerialName("st") val statuses: List<String> = emptyList(),
        @SerialName("su") val studios: List<String> = emptyList(),
        @SerialName("dr") val directors: List<String> = emptyList(),
    )

    fun parse(rawJson: String): List<S3CatalogIndexEntry> {
        val root = json.decodeFromString<RootDto>(rawJson)
        val out = ArrayList<S3CatalogIndexEntry>(root.items.size)
        for (item in root.items) {
            if (item.id <= 0) continue
            val localized = if (item.localizedTitles.isNotEmpty()) {
                buildMap(item.localizedTitles.size) {
                    item.localizedTitles.forEach { (rawLang, rawTitle) ->
                        val lang = rawLang.trim().lowercase()
                        val locTitle = rawTitle.trim()
                        if (lang.isNotEmpty() && locTitle.isNotEmpty()) put(lang, locTitle)
                    }
                }
            } else {
                emptyMap()
            }
            val haystack = buildString {
                append(item.title.lowercase())
                for (locTitle in localized.values) {
                    append('\n').append(locTitle.lowercase())
                }
                for (alt in item.otherTitles) {
                    if (alt.isNotEmpty()) append('\n').append(alt.lowercase())
                }
            }
            out += S3CatalogIndexEntry(
                animeId = item.id,
                title = item.title,
                localizedTitles = localized,
                searchHaystack = haystack,
                posterId = item.posterId,
                year = item.year,
                season = item.season,
                minAge = item.minAge,
                rating = item.rating,
                ratingCounters = item.ratingCounters,
                views = item.views,
                genres = item.genres.toLowerSet(),
                types = item.types.toLowerSet(),
                statuses = item.statuses.toLowerSet(),
                studios = item.studios.toLowerSet(),
                directors = item.directors.toLowerSet(),
            )
        }
        return out
    }

    private fun List<String>.toLowerSet(): Set<String> {
        if (isEmpty()) return emptySet()
        val out = HashSet<String>(size)
        for (raw in this) {
            val s = raw.trim().lowercase()
            if (s.isNotEmpty()) out += s
        }
        return out
    }
}
