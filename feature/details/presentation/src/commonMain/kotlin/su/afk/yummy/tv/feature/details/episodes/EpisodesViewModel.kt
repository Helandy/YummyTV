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
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_enqueue_error
import su.afk.yummy.tv.feature.details.resources.details_download_replace_delete_error
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_added
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_removed
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.dubbings.isEpisodeDubbing
import su.afk.yummy.tv.feature.details.episodes.dubbings.sameEpisodeDubbing
import su.afk.yummy.tv.feature.details.episodes.dubbings.selectEpisodeDubbingLaunchVideo
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeDownloadEnqueueResult
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeDownloadHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeDownloadPrepareResult
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeMeta
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchLaterHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchStatus
import su.afk.yummy.tv.feature.details.episodes.utils.buildEpisodeGroups
import su.afk.yummy.tv.feature.details.episodes.utils.buildEpisodeRanges
import su.afk.yummy.tv.feature.details.episodes.utils.filterEpisodeGroups
import su.afk.yummy.tv.feature.details.episodes.utils.isActive
import su.afk.yummy.tv.feature.details.episodes.utils.resolveDownloadStatuses
import su.afk.yummy.tv.feature.details.episodes.utils.watchStatus
import su.afk.yummy.tv.feature.details.mapper.episodeDubbingItems
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.model.DownloadedEpisodeAction
import su.afk.yummy.tv.feature.details.utils.mostWatchedDubbing
import su.afk.yummy.tv.feature.details.utils.playerPosterUrl
import su.afk.yummy.tv.feature.details.utils.withStars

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
    private val observeVideoDownloadStatuses: (Int, Flow<List<AnimeVideo>>) -> Flow<Map<String, EpisodesState.EpisodeDownloadUiState>>,
    private val observeWatchLaterEpisodes: ObserveWatchLaterEpisodesUseCase,
    private val stringProvider: StringProvider,
    private val analytics: DetailsAnalytics,
    private val scrollTarget: String? = null,
    private val onDownloadQueued: () -> Unit = {},
) : BaseViewModel<EpisodesState.State, EpisodesState.Event, EpisodesState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int, pendingEpisode: String?): EpisodesViewModel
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
    private var presetSources: List<AnimeVideo> = emptyList()
    private var pendingEpisodeHandled = false
    private var episodeFlagsJob: Job? = null
    private val episodeFlags by lazy {
        observeAnimeEpisodeFlags(animeId)
            .map { flags -> flags.mapKeys { (episode, _) -> episode.episodeGroupKey() } }
            .catch { emit(emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())
    }

    private var starredDubbings: Set<String> = emptySet()
    private var starredBalancers: Set<String> = emptySet()

    init {
        analytics.eventEpisodesScreenOpened(animeId, animeName = animeTitle)
        observeSourceStars()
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
        observeVideoDownloadStatuses(animeId, state.map { (it.videosState as? VideosUiState.Content)?.videos.orEmpty() }.distinctUntilChanged())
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
                showEpisodeDubbingPicker(event.video, restrictToBalancer = false)
            }

            is EpisodesState.Event.EpisodeDubbingSelected -> {
                setState { copy(pendingEpisodeDubbingSelection = null) }
                showBalancerPickerForDubbing(event.video)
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
                navigateToPlayer(event.video)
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
                navigateToPlayer(event.video)
            }

            is EpisodesState.Event.EpisodeDownloadSelected -> {
                downloadHandler.beginNewDownload()
                startEpisodeDownload(event.videos)
            }

            is EpisodesState.Event.DownloadedEpisodeSelected -> {
                val downloadedDubbing = event.download.dubbing.ifBlank { return }
                setState {
                    copy(
                        pendingDownloadedEpisodeAction = DownloadedEpisodeAction(
                            downloadId = event.download.downloadId,
                            episode = event.videos.firstOrNull()?.episode.orEmpty(),
                            downloadedDubbing = downloadedDubbing,
                            playerName = event.download.playerName,
                            qualityLabel = event.download.qualityLabel,
                            bytesDownloaded = event.download.bytesDownloaded,
                            videos = event.videos.toImmutableList(),
                            hasAlternativeDubbings = event.videos.any {
                                downloadHandler.downloadDubbingName(it) != downloadedDubbing
                            },
                        ),
                    )
                }
            }

            EpisodesState.Event.PlayDownloadedEpisodeSelected -> {
                val action = currentState.pendingDownloadedEpisodeAction ?: return
                setState { copy(pendingDownloadedEpisodeAction = null) }
                playerNavigationHandler.openDownload(action.downloadId)
            }

            EpisodesState.Event.DownloadAnotherCopySelected -> {
                val action = currentState.pendingDownloadedEpisodeAction ?: return
                val source = action.videos.firstOrNull {
                    currentState.downloadStatuses[downloadHandler.downloadStatusKey(it)]?.downloadId == action.downloadId
                } ?: return
                downloadHandler.beginNewDownload()
                setState { copy(pendingDownloadedEpisodeAction = null) }
                prepareEpisodeDownload(source, anotherCopy = true)
            }

            EpisodesState.Event.RedownloadDubbingSelected -> {
                val action = currentState.pendingDownloadedEpisodeAction ?: return
                downloadHandler.beginReplacement(action.downloadId)
                setState { copy(pendingDownloadedEpisodeAction = null) }
                showDownloadDubbingPicker(
                    videos = action.videos,
                    excludedDubbing = action.downloadedDubbing,
                )
            }

            EpisodesState.Event.DeleteDownloadedEpisodeSelected -> {
                val action = currentState.pendingDownloadedEpisodeAction ?: return
                setState { copy(pendingDownloadedEpisodeAction = null) }
                viewModelScope.launch {
                    runSuspendCatching { downloadHandler.delete(action.downloadId) }
                        .onFailure {
                            setEffect(
                                EpisodesState.Effect.ShowToast(
                                    stringProvider.getString(Res.string.details_download_replace_delete_error),
                                ),
                            )
                        }
                }
            }

            EpisodesState.Event.DownloadedEpisodeActionDismissed -> {
                setState { copy(pendingDownloadedEpisodeAction = null) }
            }

            is EpisodesState.Event.DownloadDubbingSelected -> {
                setState { copy(pendingDownloadDubbingSelection = null) }
                showDownloadBalancerPicker(event.videos)
            }

            is EpisodesState.Event.DownloadBalancerSelected -> {
                setState { copy(pendingDownloadBalancerSelection = null) }
                if (event.rememberAsPreset) {
                    viewModelScope.launch { downloadHandler.savePreset(animeId, event.video) }
                }
                prepareEpisodeDownload(event.video)
            }

            EpisodesState.Event.DownloadPresetResetSelected -> resetDownloadPreset()

            EpisodesState.Event.DownloadDubbingPickerDismissed -> {
                downloadHandler.dismissSourcePicker()
                setState { copy(pendingDownloadDubbingSelection = null) }
            }

            EpisodesState.Event.DownloadBalancerPickerDismissed -> {
                downloadHandler.dismissSourcePicker()
                setState { copy(pendingDownloadBalancerSelection = null) }
            }

            is EpisodesState.Event.DownloadQualitySelected -> enqueueSelectedDownload(event.option)

            EpisodesState.Event.DownloadQualityPickerDismissed -> {
                downloadHandler.clearPending()
                setState { copy(pendingDownloadQualitySelection = null) }
            }

            EpisodesState.Event.BalancerPickerDismissed ->
                setState { copy(pendingBalancerSelection = null) }

            EpisodesState.Event.OpenDownloadsScreenSelected -> {
                setState {
                    copy(
                        pendingDownloadedEpisodeAction = null,
                        pendingDownloadQualitySelection = null,
                        pendingDownloadBalancerSelection = null,
                        pendingDownloadDubbingSelection = null,
                    )
                }
                navigateDownloads()
            }

            is EpisodesState.Event.DownloadErrorDismissed -> {
                val episodeKey = event.episode.episodeGroupKey()
                val failedDownload = currentState.resolvedDownloadStatuses[event.episode]
                    ?.takeIf {
                        it.status == EpisodesState.EpisodeDownloadUiStatus.Failed &&
                            !it.errorMessage.isNullOrBlank()
                    }
                setState { copy(downloadErrors = (downloadErrors - episodeKey).toImmutableMap()) }
                if (failedDownload != null) {
                    viewModelScope.launch { downloadHandler.clearError(failedDownload.downloadId) }
                }
            }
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
    private suspend fun setEpisodesWatchedUpTo(action: EpisodesState.EpisodeAction, watched: Boolean) {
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
    ): Boolean =
        if (!watched) {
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
            navigateToPlayer(video)
        } else {
            showEpisodeDubbingPicker(video, restrictToBalancer = false)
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
    ): DetailsWatchProgressIndex =
        DetailsWatchProgressIndex.merge(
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
     * Старт скачивания серии: при сохранённом пресете сразу готовит качества у его источника,
     * иначе открывает выбор озвучки.
     */
    private fun startEpisodeDownload(videos: List<AnimeVideo>) {
        presetSources = videos
        viewModelScope.launch {
            val presetVideo = downloadHandler.findPresetVideo(
                animeId = animeId,
                videos = videos,
                statuses = currentState.downloadStatuses,
                resolvingKeys = currentState.resolvingDownloadKeys,
            )
            if (presetVideo == null) {
                showDownloadDubbingPicker(videos)
            } else {
                prepareEpisodeDownload(
                    video = presetVideo,
                    presetLabel = downloadHandler.presetLabel(presetVideo),
                    fallbackVideos = videos,
                )
            }
        }
    }

    private fun resetDownloadPreset() {
        val selection = currentState.pendingDownloadQualitySelection ?: return
        val episodeVideos = presetSources.filter {
            it.episode.episodeGroupKey() == selection.episode.episodeGroupKey()
        }
        downloadHandler.clearPending()
        setState { copy(pendingDownloadQualitySelection = null) }
        viewModelScope.launch { downloadHandler.clearPreset(animeId) }
        showDownloadDubbingPicker(episodeVideos)
    }

    private fun showDownloadDubbingPicker(
        videos: List<AnimeVideo>,
        excludedDubbing: String? = null,
    ) {
        val selection = downloadHandler.dubbingSelection(
            videos = videos,
            statuses = currentState.downloadStatuses,
            resolvingKeys = currentState.resolvingDownloadKeys,
            excludedDubbing = excludedDubbing,
            allVideos = (currentState.videosState as? VideosUiState.Content)?.videos ?: videos,
        )
        setState {
            copy(pendingDownloadDubbingSelection = selection)
        }
    }

    private fun showDownloadBalancerPicker(videos: List<AnimeVideo>) {
        val selection = downloadHandler.balancerSelection(
            videos = videos,
            statuses = currentState.downloadStatuses,
            resolvingKeys = currentState.resolvingDownloadKeys,
            allVideos = (currentState.videosState as? VideosUiState.Content)?.videos ?: videos,
        )
        setState {
            copy(pendingDownloadBalancerSelection = selection)
        }
    }

    /**
     * [presetLabel] задан, когда источник взят из пресета; [fallbackVideos] — видео серии, чтобы при
     * неудаче показать обычный выбор озвучки, а не оставить пользователя без пути дальше.
     */
    private fun prepareEpisodeDownload(
        video: AnimeVideo,
        presetLabel: String? = null,
        fallbackVideos: List<AnimeVideo>? = null,
        anotherCopy: Boolean = false,
    ) {
        val key = downloadHandler.downloadStatusKey(video)
        val episodeKey = video.episode.episodeGroupKey()
        if ((!anotherCopy && currentState.downloadStatuses[key]?.status?.isActive == true) || key in currentState.resolvingDownloadKeys) {
            return
        }
        viewModelScope.launch {
            setState {
                copy(
                    resolvingDownloadKeys = resolvingDownloadKeys + key,
                    downloadErrors = (downloadErrors - episodeKey).toImmutableMap(),
                )
            }
            setEffect(
                EpisodesState.Effect.ShowToast(
                    stringProvider.getString(Res.string.details_download_resolving_quality),
                ),
            )
            when (val result = downloadHandler.prepare(video)) {
                is EpisodeDownloadPrepareResult.Ready -> setState {
                    copy(
                        resolvingDownloadKeys = resolvingDownloadKeys - result.key,
                        pendingDownloadQualitySelection = result.selection.copy(presetLabel = presetLabel),
                    )
                }

                is EpisodeDownloadPrepareResult.Failure -> {
                    setState {
                        copy(
                            resolvingDownloadKeys = resolvingDownloadKeys - result.key,
                            pendingDownloadQualitySelection = null,
                            downloadErrors = (downloadErrors + (episodeKey to result.message)).toImmutableMap(),
                        )
                    }
                    fallbackVideos?.let { showDownloadDubbingPicker(it) }
                }
            }
        }
    }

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

    private fun enqueueSelectedDownload(option: EpisodesState.EpisodeDownloadQualityOption) {
        val episode = currentState.pendingDownloadQualitySelection?.episode
        val episodeKey = episode?.episodeGroupKey()
        val episodeVideos = (currentState.videosState as? VideosUiState.Content)
            ?.videos
            .orEmpty()
            .filter { it.episode == episode }
        viewModelScope.launch {
            when (
                downloadHandler.enqueue(
                    option = option,
                    animeId = animeId,
                    animeTitle = animeTitle,
                    posterUrl = posterUrl,
                    episodeVideos = episodeVideos,
                )
            ) {
                EpisodeDownloadEnqueueResult.ReplacementDeleteFailed -> {
                    val message = stringProvider.getString(Res.string.details_download_replace_delete_error)
                    if (episodeKey != null) {
                        setState {
                            copy(downloadErrors = (downloadErrors + (episodeKey to message)).toImmutableMap())
                        }
                    } else {
                        setEffect(EpisodesState.Effect.ShowToast(message))
                    }
                }

                EpisodeDownloadEnqueueResult.EnqueueFailed -> {
                    val message = stringProvider.getString(Res.string.details_download_enqueue_error)
                    if (episodeKey != null) {
                        setState {
                            copy(
                                pendingDownloadQualitySelection = null,
                                downloadErrors = (downloadErrors + (episodeKey to message)).toImmutableMap(),
                            )
                        }
                    } else {
                        setEffect(EpisodesState.Effect.ShowToast(message))
                        setState { copy(pendingDownloadQualitySelection = null) }
                    }
                }

                EpisodeDownloadEnqueueResult.Success -> {
                    setState {
                        copy(
                            pendingDownloadQualitySelection = null,
                            downloadErrors = if (episodeKey != null) {
                                (downloadErrors - episodeKey).toImmutableMap()
                            } else {
                                downloadErrors
                            },
                        )
                    }

                    onDownloadQueued()
                }

                EpisodeDownloadEnqueueResult.MissingCandidate -> Unit
            }
        }
    }

    private fun observeSourceStars() {
        viewModelScope.launch {
            sourceStars.starredDubbings.collect { starred ->
                starredDubbings = starred
                setState { copy(pendingEpisodeDubbingSelection = pendingEpisodeDubbingSelection?.withStars(starred)) }
            }
        }
        viewModelScope.launch {
            sourceStars.starredBalancers.collect { starred ->
                starredBalancers = starred
                setState { copy(pendingBalancerSelection = pendingBalancerSelection?.withStars(starred)) }
            }
        }
    }

    private fun showBalancerPickerForDubbing(video: AnimeVideo) {
        val allVideos = (currentState.videosState as? VideosUiState.Content)?.videos ?: return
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
                setState { copy(pendingBalancerSelection = selection.picker.withStars(starredBalancers)) }
            }
        }
    }

    private fun showEpisodeDubbingPicker(
        balancerVideo: AnimeVideo,
        restrictToBalancer: Boolean = true,
    ) {
        val episode = balancerVideo.episode
        val allVideos = (currentState.videosState as? VideosUiState.Content)?.videos ?: return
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
        val info = currentState.episodeInfo[episode]
        setState {
            copy(
                pendingEpisodeDubbingSelection = EpisodesState.EpisodeDubbingSelection(
                    episode = episode,
                    options = options.toImmutableList(),
                    episodeTitle = info?.title,
                ).withStars(starredDubbings),
            )
        }
    }

    private fun reportUnsupportedPlayers(picker: BalancerPickerState) {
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

    private fun navigateToPlayer(video: AnimeVideo) {
        viewModelScope.launch {
            if (!playerNavigationHandler.confirmOpen(video)) return@launch
            playerNavigationHandler.prepareNavigation(
                video = video,
                animeTitle = animeTitle,
                animeId = animeId,
                posterUrl = posterUrl,
                resumeFromMs = currentState.watchProgress.resumeFromMsFor(video),
            ).invoke()
        }
    }
}
