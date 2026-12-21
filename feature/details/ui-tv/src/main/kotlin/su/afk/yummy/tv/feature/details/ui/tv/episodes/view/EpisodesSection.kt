package su.afk.yummy.tv.feature.details.ui.tv.episodes.view

import su.afk.yummy.tv.core.designsystem.motion.rememberStateChangeFade
import su.afk.yummy.tv.core.designsystem.motion.stateChangeFade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeRange
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episodes_empty
@Composable
internal fun EpisodesSection(
    state: VideosUiState,
    animeId: Int,
    episodeGroups: List<EpisodesState.EpisodeGroup>,
    episodeRanges: List<EpisodeRange>,
    bestDubbing: String,
    watchProgress: DetailsWatchProgressIndex,
    restoreFocusRequest: Int,
    onVideoSelected: (AnimeVideo) -> Unit,
    onVideoLongPressed: (List<AnimeVideo>) -> Unit,
    watchFilter: EpisodeWatchFilter,
    onWatchFilterSelected: (EpisodeWatchFilter) -> Unit,
    episodeInfo: Map<String, AnimeEpisodeInfo> = emptyMap(),
    episodeFlags: Map<String, EpisodeFlags> = emptyMap(),
    onRetry: (() -> Unit)? = null,
) {
    val contentFade = rememberStateChangeFade(state is VideosUiState.Content)
    when (state) {
        VideosUiState.Loading, VideosUiState.NotLoaded -> EpisodesTvSkeleton()

        VideosUiState.Empty -> TvStateMessage(
            title = stringResource(Res.string.details_episodes_empty),
            icon = Icons.Filled.PlayArrow,
        )

        is VideosUiState.Error -> TvStateMessage(
            title = state.message.asString(),
            icon = Icons.Filled.Warning,
            onRetry = onRetry,
        )

        is VideosUiState.Content -> EpisodesGrid(
            animeId = animeId,
            episodeGroups = episodeGroups,
            episodeRanges = episodeRanges,
            bestDubbing = bestDubbing,
            watchProgress = watchProgress,
            restoreFocusRequest = restoreFocusRequest,
            episodeInfo = episodeInfo,
            episodeFlags = episodeFlags,
            onVideoSelected = onVideoSelected,
            onVideoLongPressed = onVideoLongPressed,
            watchFilter = watchFilter,
            onWatchFilterSelected = onWatchFilterSelected,
            modifier = Modifier.fillMaxSize().stateChangeFade(contentFade),
        )
    }
}
