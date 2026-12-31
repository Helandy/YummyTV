package su.afk.yummy.tv.feature.details.episodes.handler

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.dubbings.isEpisodeDubbing
import su.afk.yummy.tv.feature.details.episodes.dubbings.sameEpisodeDubbing
import su.afk.yummy.tv.feature.details.episodes.dubbings.selectEpisodeDubbingLaunchVideo
import su.afk.yummy.tv.feature.details.mapper.episodeDubbingItems
import su.afk.yummy.tv.feature.details.utils.withStars

/**
 * Управляет пикерами озвучки/балансера, избранными источниками и переходом в плеер со списка серий.
 */
internal class EpisodesPlaybackSelectionHandler(
    private val animeId: Int,
    private val scope: CoroutineScope,
    private val playerNavigationHandler: DetailsPlayback,
    private val sourceStars: SourceStarsHandler,
    private val analytics: DetailsAnalytics,
    private val anime4kDubbingState: StateFlow<String?>,
    private val animeMetaProvider: () -> EpisodeMeta,
    private val currentState: () -> EpisodesState.State,
    private val updateState: (EpisodesState.State.() -> EpisodesState.State) -> Unit,
) {
    private var starredDubbings: Set<String> = emptySet()
    private var starredBalancers: Set<String> = emptySet()

    fun observeSourceStars() {
        scope.launch {
            sourceStars.starredDubbings.collect { starred ->
                starredDubbings = starred
                updateState {
                    copy(pendingEpisodeDubbingSelection = pendingEpisodeDubbingSelection?.withStars(starred))
                }
            }
        }
        scope.launch {
            sourceStars.starredBalancers.collect { starred ->
                starredBalancers = starred
                updateState { copy(pendingBalancerSelection = pendingBalancerSelection?.withStars(starred)) }
            }
        }
    }

    fun showBalancerPickerForDubbing(video: AnimeVideo) {
        val allVideos = (currentState().videosState as? VideosUiState.Content)?.videos ?: return
        val dubbingVideos = allVideos.sameEpisodeDubbing(video)
        when (
            val selection = playerNavigationHandler.selectPlayer(
                video = video,
                allVideos = dubbingVideos,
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

    fun showEpisodeDubbingPicker(
        balancerVideo: AnimeVideo,
        restrictToBalancer: Boolean = true,
    ) {
        val episode = balancerVideo.episode
        val allVideos = (currentState().videosState as? VideosUiState.Content)?.videos ?: return
        // Пользователь явно выбрал балансер в пикере — сужаем озвучки до него.
        // Если балансер подставился тихо (по предпочтению) — показываем все озвучки со всех балансеров.
        val candidateVideos = if (restrictToBalancer) {
            allVideos.filter { it.player == balancerVideo.player }
        } else {
            allVideos
        }
        val options = candidateVideos.episodeDubbingItems(episode).mapNotNull { item ->
            val video = if (restrictToBalancer) {
                candidateVideos.firstOrNull { it.isEpisodeDubbing(episode, item.name) }
            } else {
                allVideos.selectEpisodeDubbingLaunchVideo(
                    episode = episode,
                    dubbingName = item.name,
                )
            }
            video?.let { EpisodesState.EpisodeDubbingOption(video = it, item = item) }
        }
        if (options.isEmpty()) {
            navigateToPlayer(balancerVideo)
            return
        }
        val info = currentState().episodeInfo[episode]
        updateState {
            copy(
                pendingEpisodeDubbingSelection = EpisodesState.EpisodeDubbingSelection(
                    episode = episode,
                    options = options.toImmutableList(),
                    episodeTitle = info?.title,
                ).withStars(starredDubbings),
            )
        }
    }

    fun navigateToPlayer(video: AnimeVideo) {
        val meta = animeMetaProvider()
        scope.launch {
            if (!playerNavigationHandler.confirmOpen(video)) return@launch
            playerNavigationHandler.prepareNavigation(
                video = video,
                animeTitle = meta.animeTitle,
                animeId = animeId,
                posterUrl = meta.posterUrl,
                resumeFromMs = currentState().watchProgress.resumeFromMsFor(video),
            ).invoke()
        }
    }

    private fun reportUnsupportedPlayers(picker: BalancerPickerState) {
        val animeTitle = animeMetaProvider().animeTitle
        picker.options
            .filter { !it.isSupported }
            .forEach { option ->
                analytics.eventEpisodesUnsupportedPlayerShown(
                    animeId = animeId,
                    animeName = animeTitle,
                    episode = picker.episodeNumber,
                    playerName = option.playerName,
                )
            }
    }
}
