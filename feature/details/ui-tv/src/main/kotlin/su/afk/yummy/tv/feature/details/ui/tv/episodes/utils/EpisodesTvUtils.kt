package su.afk.yummy.tv.feature.details.ui.tv.episodes.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episodes_filter_all
import su.afk.yummy.tv.feature.details.resources.details_episodes_filter_unwatched
import su.afk.yummy.tv.feature.details.resources.details_episodes_filter_watched

/** Подпись чипа фильтра серий на ТВ. */
internal fun EpisodeWatchFilter.tvChipLabelRes(): StringResource = when (this) {
    EpisodeWatchFilter.All -> Res.string.details_episodes_filter_all
    EpisodeWatchFilter.Unwatched -> Res.string.details_episodes_filter_unwatched
    EpisodeWatchFilter.Watched -> Res.string.details_episodes_filter_watched
}
