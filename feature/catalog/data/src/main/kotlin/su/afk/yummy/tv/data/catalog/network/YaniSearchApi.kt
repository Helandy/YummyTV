package su.afk.yummy.tv.data.catalog.network

import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchHit
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchQuery
import su.afk.yummy.tv.data.catalog.dto.YaniSearchGenresDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchGenresResponseDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchItemDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchPosterDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchRatingDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchResponseDto
import su.afk.yummy.tv.domain.catalog.model.SearchFilters

/** Каталог yani; при недоступности yani читает собственную копию на сервере YummyTV ([YaniMirrorFallback]). */
class YaniSearchApi(
    private val clientProvider: YaniHttpClientProvider,
    private val fallback: YaniMirrorFallback,
) {
    suspend fun search(query: String, filters: SearchFilters, limit: Int, offset: Int): List<YaniSearchItemDto> {
        val params: HttpRequestBuilder.() -> Unit = {
            query.takeIf { it.isNotBlank() }?.let { parameter("q", it) }
            filters.genres.forEach { parameter("genres", it) }
            filters.excludedGenres.forEach { parameter("exclude_genres", it) }
            filters.types.forEach { parameter("types", it) }
            filters.statuses.forEach { parameter("status", it) }
            filters.fromYear?.let { parameter("from_year", it) }
            filters.toYear?.let { parameter("to_year", it) }
            filters.seasons.forEach { parameter("season", it) }
            filters.ageRatings.forEach { parameter("min_age", it) }
            parameter("sort", filters.sort.apiValue)
            parameter("sort_forward", filters.sortForward)
            parameter("limit", limit)
            parameter("offset", offset)
        }
        val mirrorQuery = StaticMirrorCatalogSearchQuery(
            q = query.takeIf { it.isNotBlank() },
            genres = filters.genres.toList(),
            excludeGenres = filters.excludedGenres.toList(),
            types = filters.types.toList(),
            statuses = filters.statuses.toList(),
            fromYear = filters.fromYear,
            toYear = filters.toYear,
            seasons = filters.seasons.toList(),
            minAges = filters.ageRatings.map { it.toString() },
            sort = filters.sort.apiValue,
            sortForward = filters.sortForward,
            limit = limit,
            offset = offset,
        )
        return list(params, mirrorQuery)
    }

    suspend fun getRandomAnime(): List<YaniSearchItemDto> = list(
        params = {
            parameter("sort", "random")
            parameter("limit", 1)
            parameter("offset", 0)
        },
        mirrorQuery = StaticMirrorCatalogSearchQuery(sort = "random", limit = 1, offset = 0),
    )

    suspend fun getGenres(): YaniSearchGenresDto = fallback.call(
        primary = {
            clientProvider.get().get("$YANI_BASE_URL/anime/genres").body<YaniSearchGenresResponseDto>().response
        },
        mirror = { fallback.mirrorGetBody<YaniSearchGenresResponseDto>("/yani/anime/genres").response },
    )

    private suspend fun list(
        params: HttpRequestBuilder.() -> Unit,
        mirrorQuery: StaticMirrorCatalogSearchQuery,
    ): List<YaniSearchItemDto> = fallback.call(
        primary = { clientProvider.get().get("$YANI_BASE_URL/anime", params).body<YaniSearchResponseDto>().response },
        mirror = {
            fallback.mirrorCatalogSearch(
                query = mirrorQuery,
                mapHits = { hits -> hits.map(::toSearchItemDto) },
            )
        },
    )

    private fun toSearchItemDto(hit: StaticMirrorCatalogSearchHit): YaniSearchItemDto = YaniSearchItemDto(
        animeId = hit.animeId,
        title = hit.title,
        description = "",
        poster = hit.posterId?.let { id ->
            YaniSearchPosterDto(
                small = "//static.yani.tv/posters/small/$id.jpg",
                medium = "//static.yani.tv/posters/medium/$id.jpg",
                big = "//static.yani.tv/posters/big/$id.jpg",
                fullsize = "//static.yani.tv/posters/fullsize/$id.jpg",
                mega = "//static.yani.tv/posters/mega/$id.jpg",
            )
        },
        rating = hit.rating?.let { YaniSearchRatingDto(average = it) },
        year = hit.year,
    )

}
