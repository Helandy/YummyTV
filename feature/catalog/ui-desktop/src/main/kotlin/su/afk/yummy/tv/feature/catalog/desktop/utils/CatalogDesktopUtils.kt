package su.afk.yummy.tv.feature.catalog.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_default
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_latest
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_popular
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_rating
import su.afk.yummy.tv.core.designsystem.desktop.desktop_order_top
import su.afk.yummy.tv.domain.catalog.model.SearchSort

internal fun SearchSort.labelRes(): StringResource = when (this) {
    SearchSort.TOP -> Res.string.desktop_order_top
    SearchSort.RATING -> Res.string.desktop_order_rating
    SearchSort.VIEWS -> Res.string.desktop_order_popular
    SearchSort.ID -> Res.string.desktop_order_latest
    else -> Res.string.desktop_order_default
}

internal fun SearchSort.testTagName(): String = when (this) {
    SearchSort.TOP -> "orderTop"
    SearchSort.RATING -> "orderRating"
    SearchSort.VIEWS -> "orderPopular"
    SearchSort.ID -> "orderLatest"
    else -> "orderDefault"
}
