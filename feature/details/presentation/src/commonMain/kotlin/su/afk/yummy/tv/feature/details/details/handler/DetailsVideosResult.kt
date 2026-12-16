package su.afk.yummy.tv.feature.details.details.handler

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.details.model.SubscriptionOption
import su.afk.yummy.tv.feature.details.details.model.VideosUiState

internal data class DetailsVideosResult(
    val videos: List<AnimeVideo>,
    val videosState: VideosUiState,
    val subscriptions: List<SubscriptionOption>,
)
