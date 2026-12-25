package su.afk.yummy.tv.feature.details.episodes.handler

import su.afk.yummy.tv.feature.details.episodes.EpisodesState

internal sealed interface EpisodeDownloadPrepareResult {
    val key: String

    data class Ready(
        override val key: String,
        val selection: EpisodesState.EpisodeDownloadQualitySelection,
    ) : EpisodeDownloadPrepareResult

    data class Failure(
        override val key: String,
        val message: String,
    ) : EpisodeDownloadPrepareResult
}
