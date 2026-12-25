package su.afk.yummy.tv.data.catalog.mapper

import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchHit
import su.afk.yummy.tv.core.utils.poster.animePosterOrNull
import su.afk.yummy.tv.data.catalog.dto.YaniSearchItemDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchPosterDto
import su.afk.yummy.tv.data.catalog.dto.YaniSearchRatingDto
import su.afk.yummy.tv.domain.catalog.model.SearchItem

internal fun YaniSearchItemDto.toSearchItem(): SearchItem? {
    val id = animeId ?: return null
    return SearchItem(
        id = id,
        title = title,
        description = description,
        poster = poster?.let { animePosterOrNull(it.small, it.medium, it.big, it.fullsize, it.mega) },
        rating = rating?.average?.takeIf { it > 0.0 },
        year = year,
    )
}

internal fun StaticMirrorCatalogSearchHit.toSearchItemDto(): YaniSearchItemDto = YaniSearchItemDto(
    animeId = animeId,
    title = title,
    description = "",
    poster = posterId?.let { id ->
        YaniSearchPosterDto(
            small = "//static.yani.tv/posters/small/$id.jpg",
            medium = "//static.yani.tv/posters/medium/$id.jpg",
            big = "//static.yani.tv/posters/big/$id.jpg",
            fullsize = "//static.yani.tv/posters/fullsize/$id.jpg",
            mega = "//static.yani.tv/posters/mega/$id.jpg",
        )
    },
    rating = rating?.let { YaniSearchRatingDto(average = it) },
    year = year,
)
