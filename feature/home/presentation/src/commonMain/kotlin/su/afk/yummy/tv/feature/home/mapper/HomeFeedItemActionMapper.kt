package su.afk.yummy.tv.feature.home.mapper

import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.feature.home.HomeState

/** Видео пока не имеет собственного экрана — событие не отправляется. */
fun HomeFeedItem.toHomeEventOrNull(): HomeState.Event? = when (val itemAction = action) {
    is HomeFeedItemAction.OpenSeries -> HomeState.Event.AnimeSelected(itemAction.seriesId, title)
    is HomeFeedItemAction.OpenCollection -> HomeState.Event.CollectionSelected(itemAction.collectionId)
    is HomeFeedItemAction.OpenVideo -> null
}
