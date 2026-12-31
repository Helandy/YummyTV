package su.afk.yummy.tv.feature.details.ui.tv.episodes.view.grid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.player.isKodikPlayerUrl
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvGridHeaderBringIntoView
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeRange
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episodes_count_title
import su.afk.yummy.tv.feature.details.resources.details_episodes_filter_empty
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.EpisodeRangeChips
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.EpisodeWatchFilterChips
import su.afk.yummy.tv.feature.details.ui.tv.utils.isAlloha

internal fun pickDefaultEpisodeVideo(
    groupVideos: List<AnimeVideo>,
    bestDubbing: String,
): AnimeVideo {
    val kodikOpts = groupVideos.filter { it.iframeUrl.isKodikPlayerUrl() && !it.isAlloha() }
    return (kodikOpts.firstOrNull { it.dubbing == bestDubbing } ?: kodikOpts.firstOrNull())
        ?: groupVideos.firstOrNull { !it.isAlloha() }
        ?: groupVideos.first()
}

internal suspend fun scrollAndFocusEpisodeItem(
    gridState: LazyGridState,
    target: Int,
    gridColumnCount: Int,
    scrollToEpisode: Boolean,
    requester: FocusRequester?,
) {
    val gridIndex = target + 1
    if (scrollToEpisode) {
        val scrollTarget = if (target < gridColumnCount) 0 else gridIndex
        val isAtHeader = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        val isTargetVisible = gridState.layoutInfo.visibleItemsInfo.any { it.index == gridIndex }
        val shouldScroll = if (scrollTarget == 0) !isAtHeader else !isTargetVisible
        if (shouldScroll) {
            gridState.scrollToItem(scrollTarget)
            withTimeoutOrNull(500L) {
                snapshotFlow {
                    gridState.layoutInfo.visibleItemsInfo.any { it.index == gridIndex }
                }.first { it }
            }
        }
    }
    requester?.let { requestFocusUntilTimeout(it) }
}

@Composable
internal fun EpisodesGridHeader(
    episodeCount: Int,
    episodeRanges: List<EpisodeRange>,
    selectedRangeIndex: Int,
    watchFilter: EpisodeWatchFilter,
    onWatchFilterSelected: (EpisodeWatchFilter) -> Unit,
    onRangeSelected: (EpisodeRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .tvGridHeaderBringIntoView()
            .fillMaxWidth()
            .padding(bottom = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.details_episodes_count_title, episodeCount),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            EpisodeWatchFilterChips(
                selected = watchFilter,
                onSelected = onWatchFilterSelected,
            )
        }
        if (episodeRanges.isNotEmpty()) {
            EpisodeRangeChips(
                ranges = episodeRanges,
                selectedRangeIndex = selectedRangeIndex,
                onRangeSelected = onRangeSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
        if (episodeCount == 0) {
            Text(
                text = stringResource(Res.string.details_episodes_filter_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}
