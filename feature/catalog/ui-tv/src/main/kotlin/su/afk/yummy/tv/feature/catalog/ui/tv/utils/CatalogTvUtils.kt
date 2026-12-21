package su.afk.yummy.tv.feature.catalog.ui.tv.utils

import su.afk.yummy.tv.domain.catalog.model.SearchFilters

internal fun SearchFilters.focusStateKey(): String = buildString {
    append("genres=")
    append(genres.sorted().joinToString(","))
    append("|excluded=")
    append(excludedGenres.sorted().joinToString(","))
    append("|types=")
    append(types.sorted().joinToString(","))
    append("|statuses=")
    append(statuses.sorted().joinToString(","))
    append("|from=")
    append(fromYear)
    append("|to=")
    append(toYear)
    append("|seasons=")
    append(seasons.sorted().joinToString(","))
    append("|ages=")
    append(ageRatings.sorted().joinToString(","))
    append("|sort=")
    append(sort.name)
    append("|forward=")
    append(sortForward)
}
