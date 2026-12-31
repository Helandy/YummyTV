package su.afk.yummy.tv.feature.details.ui.tv.episodes.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredFocusInset
import su.afk.yummy.tv.core.designsystem.focus.rememberTvGridStartExtent
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.kodik.kodikThumbnailIframeUrl
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeRange
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.episodes.utils.rangeIndexForEpisodeIndex
import su.afk.yummy.tv.feature.details.episodes.utils.watchStatus
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.grid.EpisodesGridHeader
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.grid.pickDefaultEpisodeVideo
import su.afk.yummy.tv.feature.details.ui.tv.episodes.view.grid.scrollAndFocusEpisodeItem

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EpisodesGrid(
    animeId: Int,
    episodeGroups: List<EpisodesState.EpisodeGroup>,
    episodeRanges: List<EpisodeRange>,
    bestDubbing: String,
    watchProgress: DetailsWatchProgressIndex,
    restoreFocusRequest: Int,
    episodeInfo: Map<String, AnimeEpisodeInfo>,
    episodeFlags: Map<String, EpisodeFlags>,
    onVideoSelected: (AnimeVideo) -> Unit,
    onVideoLongPressed: (List<AnimeVideo>) -> Unit,
    watchFilter: EpisodeWatchFilter,
    onWatchFilterSelected: (EpisodeWatchFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val episodeKeys = remember(episodeGroups) { episodeGroups.map { it.episode } }
    var lastFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val gridFocusRequester = remember { FocusRequester() }
    val focusRequesters = remember(episodeKeys) { List(episodeGroups.size) { FocusRequester() } }
    val scope = rememberCoroutineScope()
    var gridHasFocus by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    val selectedRangeIndex = remember(episodeRanges, lastFocusedIndex) {
        episodeRanges.rangeIndexForEpisodeIndex(lastFocusedIndex)
    }

    // Панель имеет смысл только когда у тайтла вообще есть данные серий из API
    val showEpisodeInfoPanel = remember(episodeInfo) {
        episodeInfo.values.any { !it.title.isNullOrBlank() || !it.description.isNullOrBlank() }
    }

    Column(modifier = modifier) {
        if (showEpisodeInfoPanel) {
            val focusedEpisode = episodeGroups.getOrNull(lastFocusedIndex)?.episode
            EpisodeInfoPanel(
                episode = focusedEpisode.orEmpty(),
                info = focusedEpisode?.let(episodeInfo::get),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = TvScreenPadding.Horizontal,
                        vertical = TvScreenPadding.Vertical,
                    ),
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val horizontalSpacing = TvCardSpacing.Horizontal
            // Для любой серии первого ряда стартуем с шапки (index 0): так сразу видны заголовок,
            // фильтр и чипы диапазонов, а при возврате из плеера на первый ряд нет скачка 1 → 0.
            // Для серий ниже первого ряда стартуем сразу с нужной карточки (lastFocusedIndex + 1).
            val gridColumnCount = (
                (
                    (maxWidth - TvScreenPadding.Horizontal - TvScreenPadding.Horizontal).value +
                        horizontalSpacing.value
                    ) /
                    (EpisodeCardMinWidth.value + horizontalSpacing.value)
                ).toInt().coerceAtLeast(1)
            val initialGridIndex = if (lastFocusedIndex < gridColumnCount) {
                0
            } else {
                (lastFocusedIndex + 1).coerceAtLeast(0)
            }
            val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = initialGridIndex)
            // Верхний отступ уже дала панель описания
            val gridTopPadding = if (showEpisodeInfoPanel) 8.dp else TvScreenPadding.Vertical
            val gridStartExtent = rememberTvGridStartExtent(gridTopPadding, TvCardSpacing.Vertical)

            fun requestEpisodeFocus(
                index: Int,
                scrollToEpisode: Boolean = true,
            ) {
                if (episodeGroups.isEmpty()) return
                val target = index.coerceIn(0, episodeGroups.lastIndex)
                lastFocusedIndex = target
                isRestoringFocus = true
                scope.launch {
                    try {
                        scrollAndFocusEpisodeItem(
                            gridState = gridState,
                            target = target,
                            gridColumnCount = gridColumnCount,
                            scrollToEpisode = scrollToEpisode,
                            requester = focusRequesters.getOrNull(target),
                        )
                    } finally {
                        isRestoringFocus = false
                    }
                }
            }

            LaunchedEffect(restoreFocusRequest) {
                if (restoreFocusRequest > 0) {
                    requestEpisodeFocus(lastFocusedIndex, scrollToEpisode = false)
                }
            }

            CompositionLocalProvider(
                LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(TvCardSpacing.Vertical),
            ) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = EpisodeCardMinWidth),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(gridFocusRequester)
                        .tvFocusRestorer(
                            fallback = focusRequesters.getOrNull(lastFocusedIndex) ?: FocusRequester.Default,
                            enabled = episodeGroups.isNotEmpty(),
                        )
                        .onFocusChanged { state ->
                            val gainedFocus = state.isFocused && !gridHasFocus
                            gridHasFocus = state.hasFocus
                            if (!state.hasFocus) isRestoringFocus = false
                            if (gainedFocus && episodeGroups.isNotEmpty() && !isRestoringFocus) {
                                requestEpisodeFocus(lastFocusedIndex)
                            }
                        }
                        .focusable(),
                    contentPadding = PaddingValues(
                        start = TvScreenPadding.Horizontal,
                        top = gridTopPadding,
                        end = TvScreenPadding.Horizontal,
                        bottom = TvScreenPadding.Vertical,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
                    verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical + TvTopAnchoredFocusInset),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = { "header" }) {
                        EpisodesGridHeader(
                            episodeCount = episodeGroups.size,
                            episodeRanges = episodeRanges,
                            selectedRangeIndex = selectedRangeIndex,
                            watchFilter = watchFilter,
                            onWatchFilterSelected = { filter ->
                                lastFocusedIndex = 0
                                scope.launch { gridState.scrollToItem(0) }
                                onWatchFilterSelected(filter)
                            },
                            onRangeSelected = { range ->
                                requestEpisodeFocus(index = range.startIndex, scrollToEpisode = true)
                            },
                            modifier = gridStartExtent.measure,
                        )
                    }

                    itemsIndexed(
                        episodeGroups,
                        key = { _, entry -> entry.episode },
                        contentType = { _, _ -> "item" },
                    ) { index, (episode, groupVideos) ->
                        val representative = groupVideos.firstOrNull { it.dubbing == bestDubbing }
                            ?: groupVideos.first()
                        EpisodeCard(
                            video = representative,
                            episodeNumber = episode,
                            watchStatus = groupVideos.watchStatus(watchProgress),
                            episodeTitle = episodeInfo[episode]?.title,
                            flags = episodeFlags[episode.episodeGroupKey()],
                            thumbnail = EpisodeThumbnail(
                                iframeUrl = groupVideos.kodikThumbnailIframeUrl(bestDubbing).orEmpty(),
                                animeId = animeId,
                                episode = episode,
                            ),
                            onClick = {
                                lastFocusedIndex = index
                                onVideoSelected(pickDefaultEpisodeVideo(groupVideos, bestDubbing))
                            },
                            onLongClick = {
                                lastFocusedIndex = index
                                onVideoLongPressed(groupVideos)
                            },
                            modifier = Modifier
                                .focusRequester(focusRequesters[index])
                                .tvWholeItemBringIntoView(gridStartExtent.takeIf { index < gridColumnCount })
                                .tvLazyGridRowFocusNavigation(
                                    index = index,
                                    columnCount = gridColumnCount,
                                    itemCount = episodeGroups.size,
                                    gridState = gridState,
                                    scope = scope,
                                    focusRequesterAt = focusRequesters::getOrNull,
                                    // нулевой lazy-индекс занимает заголовок с числом серий
                                    lazyIndexOffset = 1,
                                )
                                .onFocusChanged {
                                    if (it.hasFocus && !isRestoringFocus) lastFocusedIndex = index
                                },
                        )
                    }
                }
            }
        }
    }
}

private val EpisodeCardMinWidth = 220.dp
