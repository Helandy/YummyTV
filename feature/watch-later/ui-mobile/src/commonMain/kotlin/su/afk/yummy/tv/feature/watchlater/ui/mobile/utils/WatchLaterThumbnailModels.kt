package su.afk.yummy.tv.feature.watchlater.ui.mobile.utils

import su.afk.yummy.tv.domain.watchlater.model.WatchLaterItem

internal expect fun watchLaterThumbnailModels(item: WatchLaterItem): List<Any>
