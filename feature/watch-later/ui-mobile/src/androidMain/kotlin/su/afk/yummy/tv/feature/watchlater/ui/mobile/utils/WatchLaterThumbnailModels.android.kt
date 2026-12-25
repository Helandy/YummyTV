package su.afk.yummy.tv.feature.watchlater.ui.mobile.utils

import su.afk.yummy.tv.core.utils.episode.episodeThumbnailModels
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.domain.watchlater.model.WatchLaterItem

internal actual fun watchLaterThumbnailModels(item: WatchLaterItem): List<Any> =
    episodeThumbnailModels(
        thumbnail = episodeThumbnailOf(item.animeId, item.episode, item.screenshotUrl, ""),
        posterUrls = listOfNotNull(item.posterUrl.takeIf { it.isNotBlank() }),
    )
