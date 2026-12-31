package su.afk.yummy.tv.feature.details.episodes

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.utils.kodik.kodikThumbnailIframeUrl
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeInfoUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeEpisodeFlagsUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeWatchProgressUseCase
import su.afk.yummy.tv.domain.anime.usecase.RefreshAnimeVideosUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterEpisodesUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeDownloadHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeMeta
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchLaterHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodesDownloadFlowHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodesPlaybackSelectionHandler
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchStatus
import su.afk.yummy.tv.feature.details.episodes.utils.buildEpisodeGroups
import su.afk.yummy.tv.feature.details.episodes.utils.buildEpisodeRanges
import su.afk.yummy.tv.feature.details.episodes.utils.filterEpisodeGroups
import su.afk.yummy.tv.feature.details.episodes.utils.resolveDownloadStatuses
import su.afk.yummy.tv.feature.details.episodes.utils.watchStatus
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_added
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_removed
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.details.utils.mostWatchedDubbing
import su.afk.yummy.tv.feature.details.utils.playerPosterUrl

class EpisodesViewModel internal constructor(
    private val animeId: Int,
    private val pendingEpisode: String?,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
    private val navigateDownloads: () -> Unit,
    private val getAnimeDetails: GetAnimeDetailsUseCase,
    private val observeAnimeVideos: ObserveAnimeVideosUseCase,
    private val getAnimeEpisodeInfo: GetAnimeEpisodeInfoUseCase,
    private val observeAnimeEpisodeFlags: ObserveAnimeEpisodeFlagsUseCase,
    private val appearanceSettingsStore: AppearanceSettingsStore,
    private val refreshAnimeVideos: RefreshAnimeVideosUseCase,
    private val observeAnimeWatchProgress: ObserveAnimeWatchProgressUseCase,
    private val settingsStore: PlayerSettingsStore,
    private val observeAccountSession: ObserveAccountSessionUseCase,
    private val playerNavigationHandler: DetailsPlayback,
    private val sourceStars: SourceStarsHandler,
    private val downloadHandler: EpisodeDownloadHandler,
    private val watchedHandler: EpisodeWatchedHandler,
    private val watchLaterHandler: EpisodeWatchLaterHandler,
    private val observeVideoDownloadStatuses: (
        Int,
        Flow<List<AnimeVideo>>,
    ) -> Flow<Map<String, EpisodesState.EpisodeDownloadUiState>>,
    private val observeWatchLaterEpisodes: ObserveWatchLaterEpisodesUseCase,
    private val stringProvider: StringProvider,
    private val analytics: DetailsAnalytics,
    private val scrollTarget: String? = null,
    private val onDownloadQueued: () -> Unit = {},
) : BaseViewModel<EpisodesState.State, EpisodesState.Event, EpisodesState.Effect>() {

    fun interface Factory {
        fun create(
            animeId: Int,
            pendingEpisode: String?,
        ): EpisodesViewModel
    }

    override fun createInitialState() = EpisodesState.State(
        animeId = animeId,
        scrollTarget = scrollTarget,
    )

    private val anime4kDubbingState = settingsStore.anime4kDubbing(animeId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    private var animeTitle = ""
    private var posterUrl = ""
    private var localWatchProgress: List<AnimeWatchProgress> = emptyList()
    private var isSignedIn = false
    private var pendingEpisodeHandled = false
    private var episodeFlagsJob: Job? = null
    private val episodeFlags by lazy {
        observeAnimeEpisodeFlags(animeId)
            .map { flags -> flags.mapKeys { (episode, _) -> episode.episodeGroupKey() } }
            .catch { emit(emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())
    }

    private val downloadFlowHandler = EpisodesDownloadFlowHandler(
        animeId = animeId,
        scope = viewModelScope,
        downloadHandler = downloadHandler,
        playerNavigationHandler = playerNavigationHandler,
        stringProvider = stringProvider,
        navigateDownloads = navigateDownloads,
        onDownloadQueued = onDownloadQueued,
        animeMetaProvider = { EpisodeMeta(animeTitle = animeTitle, posterUrl = posterUrl) },
        currentState = { currentState },
        updateState = ::setState,
        emitEffect = ::setEffect,
    )

    private val playbackSelectionHandler = EpisodesPlaybackSelectionHandler(
        animeId = animeId,
        scope = viewModelScope,
        playerNavigationHandler = playerNavigationHandler,
        sourceStars = sourceStars,
        analytics = analytics,
        anime4kDubbingState = anime4kDubbingState,
        animeMetaProvider = { EpisodeMeta(animeTitle = animeTitle, posterUrl = posterUrl) },
        currentState = { currentState },
        updateState = ::setState,
    )

    init {
        analytics.eventEpisodesScreenOpened(animeId, animeName = animeTitle)
        playbackSelectionHandler.observeSourceStars()
        appLifecycleSettingsStore.notificationPermissionRequested
            .onEach { requested -> setState { copy(notificationPermissionRequested = requested) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { loadMeta() }
        viewModelScope.launch { loadVideos() }
        viewModelScope.launch { loadEpisodeInfo() }
        appearanceSettingsStore.showEpisodeFlags
            .distinctUntilChanged()
            .onEach { enabled -> applyEpisodeFlags(enabled) }
            .launchIn(viewModelScope)
        observeWatchLaterEpisodes(animeId)
            .onEach { episodes ->
                setState { copy(watchLaterEpisodes = episodes.toPersistentSet()) }
            }
            .launchIn(viewModelScope)
        observeVideoDownloadStatuses(
            animeId,
            state.map {
                (it.videosState as? VideosUiState.Content)?.videos.orEmpty()
            }.distinctUntilChanged(),
        )
            .onEach { statuses ->
                val uiStatuses = statuses.toImmutableMap()
                setState {
                    copy(
                        downloadStatuses = uiStatuses,
                        resolvedDownloadStatuses = resolveDownloadStatuses(
                            episodeGroups,
                            uiStatuses,
                        ),
                    )
                }
            }
            .launchIn(viewModelScope)
        observeAnimeWatchProgress(animeId)
            .flowOn(Dispatchers.Default)
            .onEach { progress ->
                localWatchProgress = progress
                updateMergedWatchProgress()
            }
            .launchIn(viewModelScope)
        var sessionSeen = false
        observeAccountSession()
            .onEach { session ->
                val wasSignedIn = isSignedIn
                // Первая эмиссия — стартовое состояние: видео и так грузятся с учётом входа (кэш не старше
                // 5 минут, иначе сеть с серверным прогрессом), принудительный рефреш был бы дублем.
                val firstEmission = !sessionSeen
                sessionSeen = true
                isSignedIn = session.isAuthorized
                if (isSignedIn && !wasSignedIn) {
                    if (!firstEmission) viewModelScope.launch { refreshVideosFromNetwork() }
                } else if (!isSignedIn) {
                    updateMergedWatchProgress(serverVideos = emptyList())
                }
            }
            .launchIn(viewModelScope)
    }

    private fun episodeAction(group: List<AnimeVideo>): EpisodesState.EpisodeAction? {
        val episode = group.firstOrNull()?.episode?.takeIf { it.isNotBlank() } ?: return null
        val state = currentState
        return EpisodesState.EpisodeAction(
            episode = episode,
            videos = group.toImmutableList(),
            isWatched = state.watchProgress.bestFor(group)?.isWatchedProgress() == true,
            hasProgress = group.watchStatus(state.watchProgress) != EpisodeWatchStatus.None,
            isInWatchLater = episode.episodeGroupKey() in state.watchLaterEpisodes,
        )
    }

    private suspend fun toggleWatchLater(action: EpisodesState.EpisodeAction) {
        watchLaterHandler.toggle(
            animeId = animeId,
            episode = action.episode,
            isInWatchLater = action.isInWatchLater,
            meta = EpisodeMeta(
                animeTitle = animeTitle,
                posterUrl = posterUrl,
                screenshotUrl = episodeThumbnailIframeUrl(action.episode),
            ),
        )
        // Список отложенных на этом экране не виден, поэтому подтверждаем действие тостом.
        setEffect(
            EpisodesState.Effect.ShowToast(
                stringProvider.getString(
                    if (action.isInWatchLater) {
                        Res.string.details_episode_watch_later_removed
                    } else {
                        Res.string.details_episode_watch_later_added
                    },
                ),
            ),
        )
    }

    override fun onEvent(event: EpisodesState.Event) {
        when (event) {
            is EpisodesState.Event.DubbingsSelected ->
                nav.navigate(detailsNavigator.getEpisodeDubbingsDest(animeId, event.episode))
            EpisodesState.Event.NotificationPermissionRequested -> viewModelScope.launch {
                appLifecycleSettingsStore.markNotificationPermissionRequested()
            }

            EpisodesState.Event.BackSelected -> nav.back()
            EpisodesState.Event.RetryVideosSelected -> viewModelScope.launch { loadVideos() }
            is EpisodesState.Event.WatchFilterSelected -> setState {
                copy(watchFilter = event.filter).withVisibleGroups()
            }

            is EpisodesState.Event.EpisodeDescriptionToggled -> setState {
                copy(
                    expandedEpisodeDescriptions = if (event.episode in expandedEpisodeDescriptions) {
                        expandedEpisodeDescriptions - event.episode
                    } else {
                        expandedEpisodeDescriptions + event.episode
                    },
                )
            }

            is EpisodesState.Event.EpisodeSelected -> {
                analytics.eventEpisodesVideoSelected(animeId, event.video.id, animeName = animeTitle)
                playbackSelectionHandler.showEpisodeDubbingPicker(event.video, restrictToBalancer = false)
            }

            is EpisodesState.Event.EpisodeDubbingSelected -> {
                setState { copy(pendingEpisodeDubbingSelection = null) }
                playbackSelectionHandler.showBalancerPickerForDubbing(event.video)
            }

            is EpisodesState.Event.DubbingStarToggled ->
                viewModelScope.launch { sourceStars.toggleDubbing(event.name) }

            is EpisodesState.Event.BalancerStarToggled ->
                viewModelScope.launch { sourceStars.toggleBalancer(event.playerName) }

            EpisodesState.Event.EpisodeDubbingPickerDismissed ->
                setState { copy(pendingEpisodeDubbingSelection = null) }

            is EpisodesState.Event.EpisodeActionsRequested -> {
                val action = episodeAction(event.videos) ?: return
                setState { copy(pendingEpisodeAction = action) }
            }

            is EpisodesState.Event.PlaySelected -> {
                analytics.eventEpisodesVideoSelected(animeId, event.video.id, animeName = animeTitle)
                playbackSelectionHandler.navigateToPlayer(event.video)
            }

            is EpisodesState.Event.ToggleWatched -> {
                val action = episodeAction(event.videos) ?: return
                viewModelScope.launch { toggleEpisodeWatched(action) }
            }

            is EpisodesState.Event.ToggleWatchedThrough -> {
                val action = episodeAction(event.videos) ?: return
                viewModelScope.launch { setEpisodesWatchedUpTo(action, !action.isWatched) }
            }

            is EpisodesState.Event.ToggleLater -> {
                val action = episodeAction(event.videos) ?: return
                viewModelScope.launch { toggleWatchLater(action) }
            }

            EpisodesState.Event.EpisodeWatchedToggled -> {
                val action = currentState.pendingEpisodeAction ?: return
                setState { copy(pendingEpisodeAction = null) }
                viewModelScope.launch { toggleEpisodeWatched(action) }
            }

            EpisodesState.Event.EpisodeWatchedCleared -> {
                val action = currentState.pendingEpisodeAction ?: return
                setState { copy(pendingEpisodeAction = null) }
                viewModelScope.launch { toggleEpisodeWatched(action.copy(isWatched = true)) }
            }

            is EpisodesState.Event.EpisodesWatchedUpToChanged -> {
                val action = currentState.pendingEpisodeAction ?: return
                setState { copy(pendingEpisodeAction = null) }
                viewModelScope.launch { setEpisodesWatchedUpTo(action, event.watched) }
            }

            EpisodesState.Event.EpisodeWatchLaterToggled -> {
                val action = currentState.pendingEpisodeAction ?: return
                setState { copy(pendingEpisodeAction = null) }
                viewModelScope.launch {
                    toggleWatchLater(action)
                }
            }

            EpisodesState.Event.EpisodeActionsDismissed ->
                setState { copy(pendingEpisodeAction = null) }

            is EpisodesState.Event.BalancerConfirmed -> {
                analytics.eventEpisodesBalancerConfirmed(animeId, event.video, animeName = animeTitle)
                setState { copy(pendingBalancerSelection = null) }
                playbackSelectionHandler.navigateToPlayer(event.video)
            }

            is EpisodesState.Event.EpisodeDownloadSelected ->
                downloadFlowHandler.startNewDownload(event.videos)

            is EpisodesState.Event.DownloadedEpisodeSelected ->
                downloadFlowHandler.onDownloadedEpisodeSelected(event.videos, event.download)

            EpisodesState.Event.PlayDownloadedEpisodeSelected ->
                downloadFlowHandler.playDownloadedEpisode()

            EpisodesState.Event.DownloadAnotherCopySelected ->
                downloadFlowHandler.downloadAnotherCopy()

            EpisodesState.Event.RedownloadDubbingSelected ->
                downloadFlowHandler.redownloadDubbing()

            EpisodesState.Event.DeleteDownloadedEpisodeSelected ->
                downloadFlowHandler.deleteDownloadedEpisode()

            EpisodesState.Event.DownloadedEpisodeActionDismissed ->
                setState { copy(pendingDownloadedEpisodeAction = null) }

            is EpisodesState.Event.DownloadDubbingSelected ->
                downloadFlowHandler.onDownloadDubbingSelected(event.videos)

            is EpisodesState.Event.DownloadBalancerSelected ->
                downloadFlowHandler.onDownloadBalancerSelected(event.video, event.rememberAsPreset)

            EpisodesState.Event.DownloadPresetResetSelected ->
                downloadFlowHandler.resetDownloadPreset()

            EpisodesState.Event.DownloadDubbingPickerDismissed ->
                downloadFlowHandler.dismissDownloadDubbingPicker()

            EpisodesState.Event.DownloadBalancerPickerDismissed ->
                downloadFlowHandler.dismissDownloadBalancerPicker()

            is EpisodesState.Event.DownloadQualitySelected ->
                downloadFlowHandler.enqueueSelectedDownload(event.option)

            EpisodesState.Event.DownloadQualityPickerDismissed ->
                downloadFlowHandler.dismissDownloadQualityPicker()

            EpisodesState.Event.BalancerPickerDismissed ->
                setState { copy(pendingBalancerSelection = null) }

            EpisodesState.Event.OpenDownloadsScreenSelected ->
                downloadFlowHandler.openDownloadsScreen()

            is EpisodesState.Event.DownloadErrorDismissed ->
                downloadFlowHandler.dismissDownloadError(event.episode)
        }
    }

    /**
     * Ручная отметка серии просмотренной и её снятие.
     *
     * Список серий перечитывается с сервера: серверные отметки кешируются вместе с видео, и без
     * этого снятая отметка вернулась бы при следующем слиянии локального и серверного прогресса.
     * Локальное состояние подхватит подписка [observeAnimeWatchProgress] — вручную его не трогаем.
     */
    private suspend fun toggleEpisodeWatched(action: EpisodesState.EpisodeAction) {
        val succeeded = applyEpisodeWatched(
            episode = action.episode,
            videos = action.videos,
            watched = !action.isWatched,
        )
        finishWatchedChange(succeeded)
    }

    /**
     * Массовая отметка: выбранная серия и все предыдущие по порядку списка серий. Уже находящиеся
     * в нужном состоянии серии пропускаются; список серий с сервера перечитывается один раз.
     */
    private suspend fun setEpisodesWatchedUpTo(
        action: EpisodesState.EpisodeAction,
        watched: Boolean,
    ) {
        val succeeded = watchedHandler.setWatchedThrough(
            animeId = animeId,
            groups = currentState.episodeGroups,
            targetEpisode = action.episode,
            progressProvider = { currentState.watchProgress },
            watched = watched,
            bestDubbing = currentState.bestDubbing,
            meta = EpisodeMeta(
                animeTitle = animeTitle,
                posterUrl = posterUrl,
            ),
            isSignedIn = isSignedIn,
            fallback = EpisodesState.EpisodeGroup(action.episode, action.videos),
        )
        finishWatchedChange(succeeded)
    }

    private suspend fun applyEpisodeWatched(
        episode: String,
        videos: List<AnimeVideo>,
        watched: Boolean,
    ): Boolean = if (!watched) {
        watchedHandler.unmarkWatched(
            animeId = animeId,
            episode = episode,
            videos = videos,
            isSignedIn = isSignedIn,
        )
    } else {
        watchedHandler.markWatched(
            animeId = animeId,
            episode = episode,
            videos = videos,
            bestDubbing = currentState.bestDubbing,
            existing = currentState.watchProgress.bestFor(videos),
            meta = EpisodeMeta(
                animeTitle = animeTitle,
                posterUrl = posterUrl,
            ),
            isSignedIn = isSignedIn,
        )
    }

    private suspend fun finishWatchedChange(succeeded: Boolean) {
        if (!succeeded) {
            setEffect(
                EpisodesState.Effect.ShowToast(
                    stringProvider.getString(Res.string.details_episode_watched_sync_failed),
                ),
            )
        }
        if (isSignedIn) {
            refreshVideosFromNetwork()
        }
    }

    private suspend fun loadMeta() {
        runSuspendCatching { getAnimeDetails(animeId) }.onSuccess { details ->
            animeTitle = details.title
            setState { copy(title = details.title) }
            posterUrl = details.playerPosterUrl()
        }
    }

    private suspend fun loadEpisodeInfo() {
        val info = runSuspendCatching { getAnimeEpisodeInfo(animeId) }.getOrDefault(emptyMap())
        if (info.isNotEmpty()) {
            setState { copy(episodeInfo = info.toImmutableMap()) }
        }
    }

    /**
     * Пометки грузим один раз и только при включённой настройке; выключение лишь прячет их. У длинных тайтлов
     * первые пометки приходят до окончания загрузки всех серий.
     */
    private fun applyEpisodeFlags(enabled: Boolean) {
        episodeFlagsJob?.cancel()
        if (!enabled) {
            setState { copy(episodeFlags = persistentMapOf()) }
            return
        }
        episodeFlagsJob = viewModelScope.launch {
            episodeFlags.collect { flags -> setState { copy(episodeFlags = flags.toImmutableMap()) } }
        }
    }

    private suspend fun loadVideos() {
        setState { copy(videosState = VideosUiState.Loading) }
        var latest: List<AnimeVideo>? = null
        try {
            observeAnimeVideos(animeId).collect { rows ->
                setVideos(rows)
                latest = rows
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (latest == null) {
                setState {
                    copy(
                        videosState = VideosUiState.Error(UiText.Failure(e)),
                        watchProgress = DetailsWatchProgressIndex.Empty,
                    ).withVisibleGroups()
                }
            }
            return
        }
        latest?.let(::consumePendingEpisode)
    }

    /**
     * Автозапуск/пикер для эпизода, с которым открыли экран (например, из истории просмотров).
     * `episodeGroupKey()`, а не точное сравнение строк — [pendingEpisode] приходит из другого API
     * (история), где нормализация номера серии может отличаться от `/anime/{id}/videos`.
     */
    private fun consumePendingEpisode(videos: List<AnimeVideo>) {
        if (pendingEpisodeHandled) return
        val target = pendingEpisode ?: return
        pendingEpisodeHandled = true
        val candidates = videos.filter { it.episode.episodeGroupKey() == target.episodeGroupKey() }
        val video = candidates.firstOrNull() ?: return
        if (candidates.size <= 1) {
            playbackSelectionHandler.navigateToPlayer(video)
        } else {
            playbackSelectionHandler.showEpisodeDubbingPicker(video, restrictToBalancer = false)
        }
    }

    private suspend fun refreshVideosFromNetwork() {
        runSuspendCatching { refreshAnimeVideos(animeId) }
            .onSuccess { videos -> setVideos(videos) }
    }

    /**
     * Тяжёлая часть (группы серий, индекс прогресса, самая смотримая озвучка) считается на Default,
     * а в состояние уходит готовым значением. Если локальный прогресс изменился за время расчёта,
     * индекс пересобирается уже в [setState].
     */
    private suspend fun setVideos(videos: List<AnimeVideo>) {
        val localProgress = localWatchProgress
        val derived = withContext(Dispatchers.Default) {
            VideosDerived(
                groups = buildEpisodeGroups(videos),
                progress = buildWatchProgressIndex(videos, localProgress),
                bestDubbing = videos.mostWatchedDubbing(),
            )
        }
        setState {
            copy(
                videosState = if (videos.isEmpty()) {
                    VideosUiState.Empty
                } else {
                    VideosUiState.Content(
                        videos.toImmutableList(),
                    )
                },
                watchProgress = if (localProgress === localWatchProgress) {
                    derived.progress
                } else {
                    buildWatchProgressIndex(videos)
                },
                episodeGroups = derived.groups,
                bestDubbing = derived.bestDubbing,
                resolvedDownloadStatuses = resolveDownloadStatuses(derived.groups, downloadStatuses),
            ).withVisibleGroups()
        }
    }

    private fun updateMergedWatchProgress(
        serverVideos: List<AnimeVideo> = (currentState.videosState as? VideosUiState.Content)?.videos.orEmpty(),
    ) {
        setState { copy(watchProgress = buildWatchProgressIndex(serverVideos)).withVisibleGroups() }
    }

    private fun EpisodesState.State.withVisibleGroups(): EpisodesState.State {
        val visible = filterEpisodeGroups(episodeGroups, watchProgress, watchFilter)
        return copy(
            visibleEpisodeGroups = visible,
            episodeRanges = buildEpisodeRanges(visible),
        )
    }

    private fun buildWatchProgressIndex(
        videos: List<AnimeVideo>,
        localEntries: List<AnimeWatchProgress> = localWatchProgress,
    ): DetailsWatchProgressIndex = DetailsWatchProgressIndex.merge(
        animeId = animeId,
        localEntries = localEntries,
        videos = videos,
    )

    private class VideosDerived(
        val groups: ImmutableList<EpisodesState.EpisodeGroup>,
        val progress: DetailsWatchProgressIndex,
        val bestDubbing: String,
    )

    /**
     * Kodik-iframe превью серии — тот же, что рисует сетка серий, чтобы в «Отложенных» была та же
     * картинка (общий ключ кэша [su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail]).
     */
    private fun episodeThumbnailIframeUrl(episode: String): String =
        (currentState.videosState as? VideosUiState.Content)
            ?.videos
            .orEmpty()
            .filter { it.episode.episodeGroupKey() == episode.episodeGroupKey() }
            .kodikThumbnailIframeUrl(currentState.bestDubbing)
            .orEmpty()
}
