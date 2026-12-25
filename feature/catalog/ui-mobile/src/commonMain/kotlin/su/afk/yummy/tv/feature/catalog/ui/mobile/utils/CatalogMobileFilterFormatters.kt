package su.afk.yummy.tv.feature.catalog.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.model.IntOption
import su.afk.yummy.tv.feature.catalog.model.StringOption
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age_g
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age_pg
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age_pg13
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age_r
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age_r17
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season_fall
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season_spring
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season_summer
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season_winter
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort_rating
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort_title
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort_top
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort_views
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort_year
import su.afk.yummy.tv.feature.catalog.resources.search_filter_status_announcement
import su.afk.yummy.tv.feature.catalog.resources.search_filter_status_ongoing
import su.afk.yummy.tv.feature.catalog.resources.search_filter_status_released
import su.afk.yummy.tv.feature.catalog.resources.search_mobile_filter_sort_id
import su.afk.yummy.tv.feature.catalog.resources.search_mobile_filter_sort_rating_counters
@Composable
internal fun statusOptions(): List<StringOption> = listOf(
    StringOption("released", stringResource(Res.string.search_filter_status_released)),
    StringOption("ongoing", stringResource(Res.string.search_filter_status_ongoing)),
    StringOption("announcement", stringResource(Res.string.search_filter_status_announcement)),
)

@Composable
internal fun seasonOptions(): List<StringOption> = listOf(
    StringOption("winter", stringResource(Res.string.search_filter_season_winter)),
    StringOption("spring", stringResource(Res.string.search_filter_season_spring)),
    StringOption("summer", stringResource(Res.string.search_filter_season_summer)),
    StringOption("fall", stringResource(Res.string.search_filter_season_fall)),
)

@Composable
internal fun ageOptions(): List<IntOption> = listOf(
    IntOption(1, stringResource(Res.string.search_filter_age_g)),
    IntOption(2, stringResource(Res.string.search_filter_age_pg)),
    IntOption(3, stringResource(Res.string.search_filter_age_pg13)),
    IntOption(4, stringResource(Res.string.search_filter_age_r17)),
    IntOption(5, stringResource(Res.string.search_filter_age_r)),
)

@Composable
internal fun SearchSort.label(): String = when (this) {
    SearchSort.TITLE -> stringResource(Res.string.search_filter_sort_title)
    SearchSort.RATING -> stringResource(Res.string.search_filter_sort_rating)
    SearchSort.RATING_COUNTERS -> stringResource(Res.string.search_mobile_filter_sort_rating_counters)
    SearchSort.VIEWS -> stringResource(Res.string.search_filter_sort_views)
    SearchSort.TOP -> stringResource(Res.string.search_filter_sort_top)
    SearchSort.ID -> stringResource(Res.string.search_mobile_filter_sort_id)
    SearchSort.YEAR -> stringResource(Res.string.search_filter_sort_year)
}
