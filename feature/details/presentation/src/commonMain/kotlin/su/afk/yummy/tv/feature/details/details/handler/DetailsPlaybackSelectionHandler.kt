package su.afk.yummy.tv.feature.details.details.handler

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.details.model.DubbingOption
import su.afk.yummy.tv.feature.details.details.model.DubbingPickerState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.dubbings.selectEpisodeDubbingLaunchVideo
import su.afk.yummy.tv.feature.details.mapper.episodeDubbingItems
import su.afk.yummy.tv.feature.details.utils.playerPosterUrl
import su.afk.yummy.tv.feature.details.utils.withStars

/**
 * Управляет пикерами озвучки/балансера, избранными источниками и переходом в плеер с экрана деталей.
 */
internal class DetailsPlaybackSelectionHandler(
    private val animeId: Int,
    private val scope: CoroutineScope,
    private val playerNavigationHandler: DetailsPlayback,
    private val sourceStars: SourceStarsHandler,
    private val analytics: DetailsAnalytics,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
    private val anime4kDubbingState: StateFlow<String?>,
    private val currentState: () -> DetailsState.State,
    private val updateState: (DetailsState.State.() -> DetailsState.State) -> Unit,
) {
    private var starredDubbings: Set<String> = emptySet()
    private var starredBalancers: Set<String> = emptySet()

    fun observeSourceStars() {
        scope.launch {
            sourceStars.starredDubbings.collect { starred ->
                starredDubbings = starred
                updateState { copy(pendingDubbingSelection = pendingDubbingSelection?.withStars(starred)) }
            }
        }
        scope.launch {
            sourceStars.starredBalancers.collect { starred ->
                starredBalancers = starred
                updateState { copy(pendingBalancerSelection = pendingBalancerSelection?.withStars(starred)) }
            }
        }
    }

    fun showDubbingPicker(
        video: AnimeVideo,
        openedByLongPress: Boolean = false,
    ) {
        val allVideos = (currentState().videosState as? VideosUiState.Content)?.videos ?: return
        val episode = video.episode
        val options = allVideos.episodeDubbingItems(episode).mapNotNull { item ->
            allVideos.selectEpisodeDubbingLaunchVideo(
                episode = episode,
                dubbingName = item.name,
            )?.let { DubbingOption(video = it, item = item) }
        }
        if (options.isEmpty()) {
            showBalancerPicker(video)
            return
        }
        updateState {
            copy(
                showContinueDubbingHint = showContinueDubbingHint && !openedByLongPress,
                pendingDubbingSelection = DubbingPickerState(
                    openedByLongPress = openedByLongPress,
                    episode = episode,
                    options = options.toImmutableList(),
                ).withStars(starredDubbings),
            )
        }
        if (openedByLongPress) {
            scope.launch { appLifecycleSettingsStore.dismissContinueDubbingHint() }
        }
    }

    fun showBalancerPicker(
        video: AnimeVideo,
        candidateVideos: List<AnimeVideo>? = null,
    ) {
        val allVideos = candidateVideos
            ?: (currentState().videosState as? VideosUiState.Content)?.videos
            ?: return
        when (
            val selection = playerNavigationHandler.selectPlayer(
                video = video,
                allVideos = allVideos,
                rememberedAnime4kDubbing = anime4kDubbingState.value,
            )
        ) {
            is DetailsPlayerSelection.Navigate -> navigateToPlayer(selection.video)
            is DetailsPlayerSelection.ShowPicker -> {
                reportUnsupportedPlayers(selection.picker)
                updateState { copy(pendingBalancerSelection = selection.picker.withStars(starredBalancers)) }
            }
        }
    }

    fun navigateToPlayer(video: AnimeVideo) {
        scope.launch {
            if (!playerNavigationHandler.confirmOpen(video)) return@launch
            val state = currentState()
            val details = state.details
            playerNavigationHandler.prepareNavigation(
                video = video,
                animeTitle = details?.title ?: "",
                animeId = animeId,
                posterUrl = details.playerPosterUrl(),
                resumeFromMs = state.watchProgress.resumeFromMsFor(video),
            ).invoke()
        }
    }

    fun resumePlayback(video: AnimeVideo) {
        val state = currentState()
        val details = state.details
        playerNavigationHandler.prepareNavigation(
            video = video,
            animeTitle = details?.title ?: "",
            animeId = animeId,
            posterUrl = details.playerPosterUrl(),
            resumeFromMs = state.watchProgress.resumeFromMsFor(video),
        ).invoke()
    }

    private fun reportUnsupportedPlayers(picker: BalancerPickerState) {
        picker.options
            .filter { !it.isSupported }
            .forEach { option ->
                analytics.eventDetailsUnsupportedPlayerShown(
                    animeId = animeId,
                    animeName = currentState().details?.title,
                    episode = picker.episodeNumber,
                    playerName = option.playerName,
                )
            }
    }
}
