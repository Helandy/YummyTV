package su.afk.yummy.tv.feature.details.ui.mobile.details.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.anime.isReleasedAnimeStatus
import su.afk.yummy.tv.core.common.episode.EpisodeReleaseCountdown
import su.afk.yummy.tv.core.common.episode.releaseCountdown
import su.afk.yummy.tv.core.designsystem.time.rememberNowEpochSeconds
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeEpisodes
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.WatchAction
import su.afk.yummy.tv.feature.details.model.DetailsWatchRestart
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_aired_with_release
import su.afk.yummy.tv.feature.details.resources.details_continue_episode
import su.afk.yummy.tv.feature.details.resources.details_library_list_completed
import su.afk.yummy.tv.feature.details.resources.details_library_list_dropped
import su.afk.yummy.tv.feature.details.resources.details_library_list_planned
import su.afk.yummy.tv.feature.details.resources.details_library_list_postponed
import su.afk.yummy.tv.feature.details.resources.details_library_list_watching
import su.afk.yummy.tv.feature.details.resources.details_loading_episodes
import su.afk.yummy.tv.feature.details.resources.details_mobile_add_library
import su.afk.yummy.tv.feature.details.resources.details_mobile_aired
import su.afk.yummy.tv.feature.details.resources.details_next_episode_release
import su.afk.yummy.tv.feature.details.resources.details_next_episode_release_unnumbered
import su.afk.yummy.tv.feature.details.resources.details_release_in_days
import su.afk.yummy.tv.feature.details.resources.details_release_in_hours
import su.afk.yummy.tv.feature.details.resources.details_release_in_minutes
import su.afk.yummy.tv.feature.details.resources.details_released_episodes
import su.afk.yummy.tv.feature.details.resources.details_unknown_count
import su.afk.yummy.tv.feature.details.resources.details_watch
import su.afk.yummy.tv.feature.details.resources.details_watch_again
import su.afk.yummy.tv.feature.details.resources.details_watch_not_found
import su.afk.yummy.tv.feature.details.resources.details_watch_restart
import su.afk.yummy.tv.feature.details.utils.formatReleaseWeekdayTime
import su.afk.yummy.tv.feature.details.utils.nextEpisodeNumber
import su.afk.yummy.tv.feature.details.utils.resolveDetailsContinueTarget
import su.afk.yummy.tv.core.utils.formatting.toCompactDecimal
import su.afk.yummy.tv.feature.details.utils.resolveDetailsWatchRestart

internal fun Int.formatViews(): String = when {
    this >= 1_000_000 -> "${(this / 1_000_000f).toCompactDecimal()}M"
    this >= 1_000 -> "${this / 1_000}K"
    else -> toString()
}

@Composable
internal fun AnimeEpisodes.formatAiredProgress(status: String?): String? {
    if (status.isReleasedAnimeStatus()) {
        val episodesCount = count ?: aired ?: return null
        return stringResource(Res.string.details_released_episodes, episodesCount)
    }
    val airedCount = aired ?: return formatReleaseCountdown()
    val totalCount = count?.toString() ?: stringResource(Res.string.details_unknown_count)
    val progress = stringResource(Res.string.details_mobile_aired, airedCount, totalCount)
    val releaseCountdown = formatReleaseCountdown() ?: return progress
    return stringResource(Res.string.details_aired_with_release, progress, releaseCountdown)
}

/** Отсчёт до [AnimeEpisodes.nextDateEpochSeconds], пересчитывается раз в минуту. */
@Composable
internal fun AnimeEpisodes.rememberReleaseCountdown(): EpisodeReleaseCountdown? {
    if (nextDateEpochSeconds == null) return null
    val nowEpochSeconds = rememberNowEpochSeconds()
    return releaseCountdown(nextDateEpochSeconds, nowEpochSeconds)
}

/** «Серия 8 — пт, 18:00»; `null`, если даты нет или серия уже вышла. */
@Composable
internal fun AnimeEpisodes.formatNextEpisodeRelease(): String? {
    val nextDate = nextDateEpochSeconds ?: return null
    rememberReleaseCountdown() ?: return null
    val dateTime = nextDate.formatReleaseWeekdayTime(rememberNowEpochSeconds())
    return nextEpisodeNumber()
        ?.let { stringResource(Res.string.details_next_episode_release, it, dateTime) }
        ?: stringResource(Res.string.details_next_episode_release_unnumbered, dateTime)
}

@Composable
private fun AnimeEpisodes.formatReleaseCountdown(): String? {
    val countdown = rememberReleaseCountdown() ?: return null
    val resource = when (countdown.unit) {
        EpisodeReleaseCountdown.TimeUnit.DAYS -> Res.plurals.details_release_in_days
        EpisodeReleaseCountdown.TimeUnit.HOURS -> Res.plurals.details_release_in_hours
        EpisodeReleaseCountdown.TimeUnit.MINUTES -> Res.plurals.details_release_in_minutes
    }
    return pluralStringResource(resource, countdown.value, countdown.value)
}

@Composable
internal fun DetailsState.State.watchAction(details: AnimeDetails): WatchAction {
    val continueTarget = (videosState as? VideosUiState.Content)?.let { content ->
        resolveDetailsContinueTarget(
            animeId = details.id,
            videos = content.videos,
            watchProgress = watchProgress,
        )
    }
    val watchRestart = (videosState as? VideosUiState.Content)?.let { content ->
        resolveDetailsWatchRestart(
            animeId = details.id,
            videos = content.videos,
            watchProgress = watchProgress,
            status = details.status,
        )
    }
    val label = when {
        isWatchLaunchPending || isWatchDataLoading -> {
            stringResource(Res.string.details_loading_episodes)
        }

        videosState is VideosUiState.Empty -> stringResource(Res.string.details_watch_not_found)
        watchRestart == DetailsWatchRestart.Restart -> stringResource(Res.string.details_watch_restart)
        watchRestart == DetailsWatchRestart.Again -> stringResource(Res.string.details_watch_again)
        continueTarget != null && continueTarget.video.episode.isNotBlank() -> {
            return WatchAction(
                label = stringResource(Res.string.details_continue_episode, continueTarget.video.episode),
                episode = continueTarget.video.episode,
            )
        }

        else -> stringResource(Res.string.details_watch)
    }
    return WatchAction(label)
}

@Composable
internal fun DetailsState.State.libraryLabel(): String = when {
    isInLibrary -> (libraryList ?: UserAnimeList.WATCHING).label()
    else -> stringResource(Res.string.details_mobile_add_library)
}

@Composable
internal fun UserAnimeList.label(): String = stringResource(
    when (this) {
        UserAnimeList.WATCHING -> Res.string.details_library_list_watching
        UserAnimeList.PLANNED -> Res.string.details_library_list_planned
        UserAnimeList.COMPLETED -> Res.string.details_library_list_completed
        UserAnimeList.POSTPONED -> Res.string.details_library_list_postponed
        UserAnimeList.DROPPED -> Res.string.details_library_list_dropped
    },
)
