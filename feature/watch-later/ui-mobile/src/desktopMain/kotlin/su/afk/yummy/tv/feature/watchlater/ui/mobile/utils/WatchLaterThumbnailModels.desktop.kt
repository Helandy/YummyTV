package su.afk.yummy.tv.feature.watchlater.ui.mobile.utils

import su.afk.yummy.tv.domain.watchlater.model.WatchLaterItem

internal actual fun watchLaterThumbnailModels(item: WatchLaterItem): List<Any> =
    listOfNotNull(
        item.screenshotUrl.takeIf { it.isNotBlank() },
        item.posterUrl.takeIf { it.isNotBlank() },
    )
