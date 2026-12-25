package su.afk.yummy.tv.feature.catalog.ui.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_latest
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_popular
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_rating
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_top
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_title
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_year
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_rating_count
import su.afk.yummy.tv.domain.catalog.model.SearchSort

internal fun SearchSort.labelRes(): StringResource = when (this) {
    SearchSort.TOP -> Res.string.desktop_order_top
    SearchSort.RATING -> Res.string.desktop_order_rating
    SearchSort.VIEWS -> Res.string.desktop_order_popular
    SearchSort.ID -> Res.string.desktop_order_latest
    SearchSort.TITLE -> Res.string.catalog_sort_title
    SearchSort.YEAR -> Res.string.catalog_sort_year
    SearchSort.RATING_COUNTERS -> Res.string.catalog_sort_rating_count
}

internal fun SearchSort.testTagName(): String = when (this) {
    SearchSort.TOP -> "orderTop"
    SearchSort.RATING -> "orderRating"
    SearchSort.VIEWS -> "orderPopular"
    SearchSort.ID -> "orderLatest"
    SearchSort.TITLE -> "orderTitle"
    SearchSort.YEAR -> "orderYear"
    SearchSort.RATING_COUNTERS -> "orderRatingCount"
}
