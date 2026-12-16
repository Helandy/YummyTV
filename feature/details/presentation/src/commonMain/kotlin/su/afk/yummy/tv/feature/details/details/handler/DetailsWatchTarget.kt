package su.afk.yummy.tv.feature.details.details.handler

import su.afk.yummy.tv.core.model.anime.AnimeVideo

internal sealed interface DetailsWatchTarget {
    data class Continue(val video: AnimeVideo) : DetailsWatchTarget
    data class Initial(val video: AnimeVideo) : DetailsWatchTarget
}
