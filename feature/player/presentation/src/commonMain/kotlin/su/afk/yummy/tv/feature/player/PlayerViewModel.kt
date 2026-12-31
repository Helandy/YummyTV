// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.feature.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.settings.PlayerMobileVideoTransformSettings
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.feature.player.behavior.AllohaSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.DefaultSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.PlayerSourceBehavior
import su.afk.yummy.tv.feature.player.delegate.PlayerNavigationDelegate
import su.afk.yummy.tv.feature.player.delegate.PlayerOfflineSourceLoader
import su.afk.yummy.tv.feature.player.delegate.PlayerPreferencesBinder
import su.afk.yummy.tv.feature.player.handler.PlayerArtworkHandler
import su.afk.yummy.tv.feature.player.handler.PlayerDisplaySettingsHandler
import su.afk.yummy.tv.feature.player.handler.PlayerEpisodeFlagsHandler
import su.afk.yummy.tv.feature.player.handler.PlayerEpisodeProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerEpisodeSwitchHandler
import su.afk.yummy.tv.feature.player.handler.PlayerFinalEpisodeActionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerLibraryAutoListHandler
import su.afk.yummy.tv.feature.player.handler.PlayerOpenSubtitlesHandler
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackErrorHandler
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceSelectionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceStreamHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamLoaderHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamResumeMode
import su.afk.yummy.tv.feature.player.host.PlayerChangePlayerHint
import su.afk.yummy.tv.feature.player.host.PlayerHostNavigation
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.host.PlayerStreamLoadRequest
import su.afk.yummy.tv.feature.player.mapper.PlayerDestinationStateMapper
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_alloha_blocked_error
import su.afk.yummy.tv.feature.player.resources.player_stream_error
import su.afk.yummy.tv.feature.player.utils.activeBalancerName
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeEpisodeSource
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.activePlayerId
import su.afk.yummy.tv.feature.player.utils.activeQuality
import su.afk.yummy.tv.feature.player.utils.activeScreenshotUrl
import su.afk.yummy.tv.feature.player.utils.activeVideoId
import su.afk.yummy.tv.feature.player.utils.artworkSource
import su.afk.yummy.tv.feature.player.utils.switchServer

/**
 * Оркестратор экрана плеера: источники, поток, прогресс.
 *
 * Поведение, зависящее от балансера, живёт в [PlayerSourceBehavior] ([AllohaSourceBehavior],
 * [DefaultSourceBehavior]); настройки, навигация и офлайн-источники — в делегатах.
 */

class PlayerViewModel internal constructor(
    private val dest: PlayerDestination,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: PlayerHostNavigation,
    private val sourceStreamHandler: PlayerSourceStreamHandler,
    private val playbackProgressHandler: PlayerPlaybackProgressHandler,
    private val preferences: PlayerPreferencesBinder,
    private val displaySettings: PlayerDisplaySettingsHandler,
    private val finalEpisodeActionHandler: PlayerFinalEpisodeActionHandler,
    private val libraryAutoListHandler: PlayerLibraryAutoListHandler,
    private val artworkHandler: PlayerArtworkHandler,
    private val destinationStateMapper: PlayerDestinationStateMapper,
    private val sourceSelectionHandler: PlayerSourceSelectionHandler,
    private val episodeProgressHandler: PlayerEpisodeProgressHandler,
    private val episodeFlagsHandler: PlayerEpisodeFlagsHandler,
    private val offlineSources: PlayerOfflineSourceLoader,
    private val navigation: PlayerNavigationDelegate,
    private val strings: StringProvider,
    private val analytics: PlayerAnalytics,
    private val allohaSource: AllohaSourceBehavior,
    private val defaultSource: DefaultSourceBehavior,
    private val openSubtitlesHandler: PlayerOpenSubtitlesHandler,
    private val connectivity: NetworkConnectivityMonitor,
) : BaseViewModel<PlayerState.State, PlayerState.Event, PlayerState.Effect>() {

    fun interface Factory {
        fun create(dest: PlayerDestination): PlayerViewModel
    }

    private var activeDest: PlayerDestination = dest

    private var pendingDestinationResumeMs: Long? = dest.resumeFromMs.takeIf { it > 0L }
    private var finalEpisodeActionJob: Job? = null

    private val changePlayerHint = PlayerChangePlayerHint(viewModelScope, ::setState) { connectivity.isOffline.value }

    /** Порядок важен: решения принимает первое поведение, чей `handles` подошёл. */
    private val sourceBehaviors: List<PlayerSourceBehavior> = listOf(allohaSource, defaultSource)

    /**
     * Живая позиция с секундного тика плеера, ещё не перенесённая в State (`-1` — нет).
     *
     * Позицию раз в секунду не кладём в State: каждый новый State перерисовывал бы весь экран плеера,
     * которому она нужна только стартовым значением нового потока. Она переносится в State перед любым
     * другим событием ([commitLivePosition]), а чтения вне событий идут через [liveState].
     */
    private var livePositionMs = NO_LIVE_POSITION
    private var liveDurationMs = 0L

    /** [currentState] с ещё не перенесённой живой позицией: для чтений вне [onEvent]. */
    private val liveState: PlayerState.State
        get() = currentState.let { state ->
            if (livePositionMs == NO_LIVE_POSITION) {
                state
            } else {
                state.copy(
                    resumeFromMs = livePositionMs,
                    playbackPositionMs = livePositionMs,
                    playbackDurationMs = liveDurationMs,
                )
            }
        }

    private val host: PlayerSourceHost = object : PlayerSourceHost {
        override val state: PlayerState.State get() = liveState
        override val scope: CoroutineScope get() = viewModelScope
        override val changePlayerHint: PlayerChangePlayerHint get() = this@PlayerViewModel.changePlayerHint

        override fun update(reducer: PlayerState.State.() -> PlayerState.State) = setState(reducer)

        override fun loadStream(request: PlayerStreamLoadRequest) = streamLoaderHandler.loadStream(
            resumeMode = request.resumeMode,
            refreshSourcesOnFailure = request.refreshSourcesOnFailure,
            selectedQualityOverride = request.selectedQualityOverride,
            forceRefresh = request.forceRefresh,
        )

        override fun refreshSourcesAndReloadStream() = streamLoaderHandler.refreshSourceGraphThenLoadStream(
            forceRefresh = true,
            selectedQualityOverride = currentState.selectedQuality,
        )

        override fun cancelStreamLoad() {
            streamLoaderHandler.cancelStreamLoad()
        }

        override fun invalidateStreamCache() = sourceStreamHandler.invalidateStreamCache(activeIframeUrl(currentState))

        override fun streamErrorMessage(): String =
            sourceStreamHandler.playbackErrorMessage(strings.getString(Res.string.player_stream_error))

        override fun allohaBlockedErrorMessage(): String = strings.getString(Res.string.player_alloha_blocked_error)
    }

    private val streamLoaderHandler = PlayerStreamLoaderHandler(
        scope = viewModelScope,
        sourceStreamHandler = sourceStreamHandler,
        displaySettings = displaySettings,
        allohaSource = allohaSource,
        defaultSource = defaultSource,
        sourceBehaviors = sourceBehaviors,
        changePlayerHint = changePlayerHint,
        host = host,
        currentState = { currentState },
        liveState = { liveState },
        updateState = ::setState,
        getPendingDestinationResumeMs = { pendingDestinationResumeMs },
        clearPendingDestinationResumeMs = { pendingDestinationResumeMs = null },
        syncBackStackDestination = ::syncBackStackDestination,
    )

    private val playbackErrorHandler = PlayerPlaybackErrorHandler(
        sourceStreamHandler = sourceStreamHandler,
        preferences = preferences,
        strings = strings,
        analytics = analytics,
        defaultSource = defaultSource,
        sourceBehaviors = sourceBehaviors,
        changePlayerHint = changePlayerHint,
        connectivity = connectivity,
        host = host,
        currentState = { currentState },
        updateState = ::setState,
        emitEffect = ::setEffect,
        activeSourceBehavior = ::activeSourceBehavior,
        changeServer = ::changeServer,
        reloadWithQuality = streamLoaderHandler::reloadWithQuality,
    )

    private val episodeSwitchHandler = PlayerEpisodeSwitchHandler(
        sourceSelectionHandler = sourceSelectionHandler,
        sourceStreamHandler = sourceStreamHandler,
        openSubtitlesHandler = openSubtitlesHandler,
        preferences = preferences,
        displaySettings = displaySettings,
        allohaSource = allohaSource,
        defaultSource = defaultSource,
        strings = strings,
        analytics = analytics,
        host = host,
        currentState = { currentState },
        updateState = ::setState,
        emitEffect = ::setEffect,
        applySourceSelection = ::applySourceSelection,
        saveContinueTarget = ::saveContinueTarget,
        reloadStreamForced = { streamLoaderHandler.loadStream(refreshSourcesOnFailure = true, forceRefresh = true) },
    )

    override fun createInitialState() = destinationStateMapper.toState(dest)

    init {
        viewModelScope.launch { playbackProgressHandler.bindAccount() }
        analytics.eventScreenOpened(dest.animeId, dest.animeTitle)
        observeArtwork()
        observeConnectivityRestore()
        sourceBehaviors.forEach { it.attach(host) }
        setState { copy(openSubtitlesAvailable = openSubtitlesHandler.isAvailable) }
        preferences.bind(host)
        if (dest.downloadId > 0L) {
            loadDownloadedDestination(dest.downloadId)
        } else if (dest.localFileUri.isNotBlank()) {
            displaySettings.observeActive(host)
            loadLocalFileDestination(dest.localFileUri, dest.animeTitle)
        } else {
            loadFinalEpisodeAction(dest.animeId)
            episodeProgressHandler.observe(host, dest.animeId)
            episodeFlagsHandler.observe(host, dest.animeId)
            displaySettings.observeActive(host)
            streamLoaderHandler.loadSourceGraph()
            streamLoaderHandler.loadStream()
        }
    }

    /**
     * Сеть пропала и вернулась, пока на экране висит ошибка воспроизведения: повторяем сами, как
     * это сделал бы пользователь кнопкой «Повторить». Если ошибка так и не появилась, тихие
     * ретраи уже справились, и вмешиваться не нужно.
     */
    private fun observeConnectivityRestore() {
        viewModelScope.launch {
            var wasOffline = false
            connectivity.isOffline.collect { offline ->
                if (offline) {
                    wasOffline = true
                } else if (wasOffline) {
                    wasOffline = false
                    if (currentState.playerError != null) onEvent(PlayerState.Event.RetryStream)
                }
            }
        }
    }

    /**
     * Обложка медиа-уведомления: при смене серии/постера сразу постер, затем превью серии
     * (Kodik резолвится по сети); новый запрос отменяет предыдущий. Превью запрашивается только
     * после того, как поток получен: для Kodik это второй запрос того же iframe, и на старте он
     * конкурировал бы с извлечением ссылки, а обложка нужна лишь уведомлению уже идущего видео.
     */
    private fun observeArtwork() {
        viewModelScope.launch {
            state.map { it.artworkSource() }
                .distinctUntilChanged()
                .collectLatest { source ->
                    setState { copy(artworkUrl = source.posterUrl.takeIf(String::isNotBlank)) }
                    state.first { it.streamUrl != null }
                    val artwork = artworkHandler.resolve(source)
                    setState { copy(artworkUrl = artwork) }
                }
        }
    }

    private fun loadDestination(newDest: PlayerDestination) {
        if (newDest == activeDest) return
        resetSourceBehaviors()
        openSubtitlesHandler.resetForNewEpisode(host)
        // Результаты старой серии отменяем, а не сверяем с activeDest: его переписывает и
        // syncBackStackDestination, и такая сверка выбрасывала граф, пришедший позже потока.
        // Онлайн-резолв прежней серии: без отмены он дописал бы своё поверх офлайн/локального потока.
        streamLoaderHandler.cancelAll()
        changePlayerHint.cancel()
        activeDest = newDest
        pendingDestinationResumeMs = newDest.resumeFromMs.takeIf { it > 0L }
        // Настройки и обучения переносим из текущего состояния: их подписки живут весь экран.
        setState {
            destinationStateMapper.toState(
                newDest,
                autoSkipOpeningsEndings = autoSkipOpeningsEndings,
                autoSkipDelaySeconds = autoSkipDelaySeconds,
                autoPlayNextEpisode = autoPlayNextEpisode,
                nextEpisodeSwitchDelaySeconds = nextEpisodeSwitchDelaySeconds,
                pictureInPictureEnabled = pictureInPictureEnabled,
            ).copy(
                playerOrientationMode = playerOrientationMode,
                openSubtitlesAvailable = openSubtitlesAvailable,
                openSubtitles = OpenSubtitlesUiState(language = openSubtitles.language),
                controlsAutoHideSeconds = controlsAutoHideSeconds,
                mobileGestureTutorialReady = mobileGestureTutorialReady,
                showMobileGestureTutorial = showMobileGestureTutorial,
                tvControlsTutorialReady = tvControlsTutorialReady,
                showTvControlsTutorial = showTvControlsTutorial,
                tvPlayerVolumeKeysEnabled = tvPlayerVolumeKeysEnabled,
                advancedPlayerVolumeEnabled = advancedPlayerVolumeEnabled,
                showOpeningOnTimeline = showOpeningOnTimeline,
                selectedSpeed = selectedSpeed,
                // Та же серия/постер — обложку не сбрасываем (observeArtwork её не пересчитает).
                artworkUrl = artworkUrl,
            )
        }
        loadFinalEpisodeAction(newDest.animeId)
        displaySettings.observeActive(host, force = true)
        episodeProgressHandler.observe(host, newDest.animeId)
        episodeFlagsHandler.observe(host, newDest.animeId)
        if (newDest.downloadId > 0L) {
            loadDownloadedDestination(newDest.downloadId)
        } else if (newDest.localFileUri.isNotBlank()) {
            loadLocalFileDestination(newDest.localFileUri, newDest.animeTitle)
        } else {
            streamLoaderHandler.loadSourceGraph()
            streamLoaderHandler.loadStream()
        }
    }

    override fun onEvent(event: PlayerState.Event) {
        if (event !is PlayerState.Event.PlaybackPositionChanged) commitLivePosition()
        when (event) {
            is PlayerState.Event.NavigateToDestination -> loadDestination(event.destination)

            PlayerState.Event.Back -> navigation.back(host)

            PlayerState.Event.MobileGestureTutorialDismissed ->
                preferences.dismissMobileGestureTutorial(host)

            PlayerState.Event.TvControlsTutorialDismissed ->
                preferences.dismissTvControlsTutorial(host)

            PlayerState.Event.OpenDetails -> {
                analytics.eventOpenDetails(currentState.animeId, animeName = currentState.animeTitle)
                navigation.openDetails(host)
            }

            PlayerState.Event.RetryStream -> {
                analytics.eventRetryStream(currentState.animeId, animeName = currentState.animeTitle)
                // Ручной повтор - бюджет тихих повторов заново.
                defaultSource.reset()
                if (currentState.isLocalFile) {
                    setState { copy(retryKey = retryKey + 1) }
                    activeDest.localFileUri.takeIf(String::isNotBlank)?.let {
                        loadLocalFileDestination(it, activeDest.animeTitle)
                    }
                } else if (currentState.isOfflinePlayback) {
                    setState { copy(retryKey = retryKey + 1) }
                    loadDownloadedDestination(activeDest.downloadId)
                } else if (activeSourceBehavior()?.onRetryRequested() != true) {
                    setState { copy(retryKey = retryKey + 1) }
                    streamLoaderHandler.loadStream(refreshSourcesOnFailure = true, forceRefresh = true)
                }
            }

            PlayerState.Event.TvAppBackgrounded ->
                navigation.returnToDetailsAfterTvBackground(host)

            PlayerState.Event.RateTitle -> {
                analytics.eventRateTitle(currentState.animeId, animeName = currentState.animeTitle)
                navigation.openRating(host)
            }

            PlayerState.Event.ManageSubscriptions -> {
                analytics.eventManageSubscriptions(currentState.animeId, animeName = currentState.animeTitle)
                navigation.openSubscriptions(host)
            }

            is PlayerState.Event.PlaybackError -> playbackErrorHandler.onPlaybackError(event)
            is PlayerState.Event.PlaybackEndedWithError -> playbackErrorHandler.onPlaybackEndedWithError(event)
            is PlayerState.Event.PlaybackStalled -> playbackErrorHandler.onPlaybackStalled(event)
            PlayerState.Event.PlaybackReady -> playbackErrorHandler.onPlaybackReady()
            PlayerState.Event.PrevEpisode -> episodeSwitchHandler.onPrevEpisode()
            is PlayerState.Event.EpisodeSelected -> episodeSwitchHandler.onEpisodeSelected(event.number)
            is PlayerState.Event.NextEpisode -> episodeSwitchHandler.onNextEpisode(event)
            is PlayerState.Event.NextEpisodeSourceSelected -> episodeSwitchHandler.onNextEpisodeSourceSelected(event)

            is PlayerState.Event.EpisodeCompleted -> {
                if (isActivePlaybackSource(event.episodeUrl)) {
                    playbackProgressHandler.reportEpisodeFullyCompleted(
                        state = currentState,
                        positionMs = event.positionMs,
                        durationMs = event.durationMs,
                    )
                    saveWatchedProgressIfNeeded(event.positionMs, event.durationMs)
                }
            }

            is PlayerState.Event.DubbingSelected -> episodeSwitchHandler.onDubbingSelected(event)
            is PlayerState.Event.BalancerSelected -> episodeSwitchHandler.onBalancerSelected(event)
            is PlayerState.Event.ServerSelected -> changeServer(event.server, event.currentPosMs)
            is PlayerState.Event.QualitySelected ->
                episodeSwitchHandler.onQualitySelected(event.quality, event.currentPosMs, event.auto)

            is PlayerState.Event.ChangeQualityAfterError -> {
                analytics.eventDecoderQualityChanged(
                    animeId = currentState.animeId,
                    animeName = currentState.animeTitle,
                    fromQuality = activeQuality(currentState),
                    quality = event.quality,
                )
                streamLoaderHandler.reloadWithQuality(event.quality, event.currentPosMs)
            }

            is PlayerState.Event.AllohaAudioTrackSelected ->
                allohaSource.onAudioTrackSelected(event.audioId, event.currentPosMs)

            is PlayerState.Event.AllohaSubtitleSelected -> {
                if (currentState.activeExternalSubtitle != null) {
                    setState { copy(activeExternalSubtitle = null, subtitleSyncOffsetMs = 0L) }
                }
                allohaSource.onSubtitleSelected(event.index, event.currentPosMs)
            }

            is PlayerState.Event.SubtitleStyleChanged ->
                preferences.saveSubtitleStyle(host, event.settings)

            PlayerState.Event.OpenSubtitlesSheetOpened ->
                openSubtitlesHandler.onSheetOpened(host)

            is PlayerState.Event.OpenSubtitlesLanguageChanged ->
                openSubtitlesHandler.onLanguageChanged(host, event.language)

            is PlayerState.Event.OpenSubtitlesQueryChanged ->
                openSubtitlesHandler.onQueryChanged(host, event.query)

            is PlayerState.Event.OpenSubtitlesSeasonChanged ->
                openSubtitlesHandler.onSeasonChanged(host, event.season)

            is PlayerState.Event.OpenSubtitlesEpisodeChanged ->
                openSubtitlesHandler.onEpisodeChanged(host, event.episode)

            is PlayerState.Event.OpenSubtitlesMediaTypeChanged ->
                openSubtitlesHandler.onMediaTypeChanged(host, event.mediaType)

            is PlayerState.Event.OpenSubtitlesCandidateSelected ->
                openSubtitlesHandler.onCandidateSelected(host, event.candidate)

            PlayerState.Event.OpenSubtitlesSearchSubmitted ->
                openSubtitlesHandler.onSearchSubmitted(host)

            is PlayerState.Event.OpenSubtitlesTrackSelected ->
                openSubtitlesHandler.onTrackSelected(host, event.item, event.currentPosMs)

            is PlayerState.Event.ExternalSubtitleCleared ->
                openSubtitlesHandler.onExternalSubtitleCleared(host, event.currentPosMs)

            is PlayerState.Event.SubtitleSyncOffsetChanged ->
                openSubtitlesHandler.onSubtitleSyncOffsetChanged(host, event.offsetMs)

            is PlayerState.Event.AdaptiveQualityLimitSelected ->
                episodeSwitchHandler.onAdaptiveQualityLimitSelected(event)

            is PlayerState.Event.AdaptiveQualityLimitBestSelected ->
                episodeSwitchHandler.onAdaptiveQualityLimitBestSelected()

            is PlayerState.Event.AdaptiveQualityToggled ->
                preferences.setAdaptiveQuality(host, event.enabled)

            is PlayerState.Event.VolumeStabilizationToggled ->
                preferences.setVolumeStabilization(host, event.enabled)

            PlayerState.Event.VideoEnhancementOverloaded ->
                playbackErrorHandler.onVideoEnhancementOverloaded()

            PlayerState.Event.DecoderMayStruggle ->
                playbackErrorHandler.onDecoderMayStruggle()

            is PlayerState.Event.VideoEnhancementModeSelected ->
                preferences.setVideoEnhancementMode(host, event.mode)

            is PlayerState.Event.SpeedSelected ->
                episodeSwitchHandler.onSpeedSelected(event.speed)

            is PlayerState.Event.ResizeModeSelected ->
                episodeSwitchHandler.onResizeModeSelected(event)

            is PlayerState.Event.OrientationModeSelected ->
                preferences.selectOrientationMode(host, event.mode)

            is PlayerState.Event.ZoomLevelSelected -> {
                analytics.eventZoomLevelSelected(currentState.animeId, event.level, animeName = currentState.animeTitle)
                displaySettings.selectZoomLevel(host, event.level)
            }

            is PlayerState.Event.MobileVideoTransformChanged ->
                displaySettings.changeMobileTransform(
                    host,
                    PlayerMobileVideoTransformSettings(
                        scale = event.scale,
                        offsetX = event.offsetX,
                        offsetY = event.offsetY,
                    ),
                )

            is PlayerState.Event.PlaybackPositionChanged -> {
                if (isActivePlaybackSource(event.episodeUrl)) {
                    val position = event.positionMs.coerceAtLeast(0L)
                    val duration = event.durationMs.coerceAtLeast(0L)
                    sourceBehaviors.forEach { it.onPlaybackPositionChanged(position) }
                    livePositionMs = position
                    liveDurationMs = duration
                    if (event.isPlayed) {
                        confirmServer(position)
                        playbackProgressHandler.recordWatchedTick(currentState, position, duration)
                    }
                    saveWatchedProgressIfNeeded(position, duration)
                }
            }

            is PlayerState.Event.SkipSegmentSelected -> {
                analytics.eventSkipSegmentSelected(
                    state = currentState,
                    type = event.type,
                    fromMs = event.fromMs,
                    toMs = event.toMs,
                )
            }

            is PlayerState.Event.SaveProgress -> {
                val s = currentState
                val snapshot = event.snapshot
                val request = playbackProgressHandler.progressSaveRequest(
                    state = s,
                    snapshot = snapshot,
                    forceRemoteSync = event.forceRemoteSync,
                    leaving = event.leaving,
                )
                // Уход из приложения: запись в app-scope, viewModelScope может отмениться раньше.
                if (event.leaving) navigation.saveProgress(request)
                viewModelScope.launch {
                    // Фоновое сохранение: сбой Room не должен уводить на экран ошибки посреди просмотра.
                    runSuspendCatching {
                        if (!event.leaving) playbackProgressHandler.saveProgress(request)
                        libraryAutoListHandler.onProgressSaved(
                            animeId = s.animeId,
                            sourceGraph = s.sourceGraph,
                            positionMs = snapshot.positionMs,
                            durationMs = snapshot.durationMs,
                        )
                    }
                }
            }
        }
    }

    /** Поведение, которое принимает решения по ошибкам и ретраям текущего источника. */
    private fun activeSourceBehavior(): PlayerSourceBehavior? = sourceBehaviors.firstOrNull { it.handles(currentState) }

    /** Переносит живую позицию в State: дальше её читают редьюсеры и UI при смене потока. */
    private fun commitLivePosition() {
        if (livePositionMs == NO_LIVE_POSITION) return
        val position = livePositionMs
        val duration = liveDurationMs
        livePositionMs = NO_LIVE_POSITION
        setState {
            copy(
                resumeFromMs = position,
                playbackPositionMs = position,
                playbackDurationMs = duration,
            )
        }
    }

    /** Меняем только поток серии, сохраняя дорожку субтитров и позицию. */
    private fun changeServer(
        server: String?,
        positionMs: Long,
    ): Boolean {
        if (server == null && (currentState.servers == null || connectivity.isOffline.value)) return false
        val next = currentState.switchServer(server, positionMs) ?: return false
        defaultSource.reset()
        setState { next }
        return true
    }

    /** Запоминаем сервер только после реального воспроизведения, а не при загрузке плейлиста. */
    private fun confirmServer(positionMs: Long) {
        val servers = currentState.servers ?: return
        if (servers.confirmed || positionMs <= 0L) return
        setState { copy(servers = servers.copy(confirmed = true)) }
        viewModelScope.launch { sourceStreamHandler.rememberServer(servers.selected) }
    }

    private fun resetSourceBehaviors() {
        sourceBehaviors.forEach { it.reset() }
    }

    private fun loadDownloadedDestination(downloadId: Long) {
        changePlayerHint.cancel()
        // Скачанный файл играет без сети: живая сессия онлайн-источника не нужна.
        sourceStreamHandler.releaseStreamSessions()
        navigation.saveProgressOnClear(host)
        viewModelScope.launch {
            val item = offlineSources.findDownloaded(downloadId)
            if (item == null) {
                setState { offlineSources.missingDownload(this) }
                return@launch
            }
            val siblings = offlineSources.findSiblings(item)
            val resumeFromMs = pendingDestinationResumeMs
                ?: offlineSources.resumePositionMs(item)
                ?: 0L
            pendingDestinationResumeMs = null
            setState { offlineSources.downloaded(this, item, siblings, resumeFromMs) }
            loadFinalEpisodeAction(item.animeId)
        }
    }

    /**
     * Переход на другую скачанную серию («Далее», «Назад», выбор из списка). Офлайн-плеер не
     * резолвит поток, а открывает загрузку выбранной серии; ключ в back stack двигается вместе
     * с [activeDest], как в [syncBackStackDestination].
     */
    private fun switchDownloadedEpisode(state: PlayerState.State) {
        val downloadId = activeEpisodeSource(state)?.downloadId?.takeIf { it > 0L } ?: return
        if (downloadId == activeDest.downloadId) return
        val destination = activeDest.copy(downloadId = downloadId, resumeFromMs = 0L)
        activeDest = destination
        pendingDestinationResumeMs = null
        // Как в сетевой ветке: поток гасим сразу и сразу переключаем выбранную серию. Иначе плеер ещё
        // держит позицию прежней серии, а отчёт прогресса уже строится по новой и пишет её не туда.
        setState { sourceStreamHandler.preparingStreamLoad(state, PlayerStreamResumeMode.SelectedSourceOnly) }
        if (nav.isPlayerCurrent) nav.replacePlayer(destination)
        loadDownloadedDestination(downloadId)
    }

    /**
     * Воспроизведение локального файла, открытого извне (ACTION_VIEW, content://).
     * Идёт по офлайн-маршруту, чтобы не запускать сетевые ретраи/резолв source-graph,
     * но с отдельным локальным data-source (флаг [PlayerState.State.isLocalFile]).
     */
    private fun loadLocalFileDestination(
        uri: String,
        title: String,
    ) {
        changePlayerHint.cancel()
        setState { offlineSources.localFile(this, uri, title) }
    }

    private fun loadFinalEpisodeAction(animeId: Int) {
        finalEpisodeActionJob?.cancel()
        setState { copy(finalEpisodeAction = PlayerFinalEpisodeAction.Loading) }
        finalEpisodeActionJob = viewModelScope.launch {
            val action = finalEpisodeActionHandler.resolve(animeId)
            setState { copy(finalEpisodeAction = action) }
        }
    }

    /**
     * Приводит ключ плеера в back stack к серии, которая реально играет.
     *
     * NavKey переживает смерть процесса (`rememberNavBackStack`), а смена серии внутри плеера
     * меняла только state ViewModel — после перезапуска приложение возвращалось на серию, с
     * которой плеер когда-то открыли. Запись делит [PLAYER_CONTENT_KEY] с текущей
     * (см. `PlayerNavRegistrar`), поэтому подмена ключа не пересоздаёт NavEntry и не рвёт
     * воспроизведение.
     */
    private fun syncBackStackDestination() {
        if (activeDest.downloadId > 0L || activeDest.localFileUri.isNotBlank()) return
        val state = currentState
        val iframeUrl = activeIframeUrl(state)
        val episode = activeEpisode(state)
        if (iframeUrl.isBlank() || episode.isBlank()) return

        val destination = activeDest.copy(
            iframeUrl = iframeUrl,
            episode = episode,
            playerName = activeBalancerName(state),
            dubbing = activeDubbingName(state),
            selectedVideoId = activeVideoId(state),
            selectedPlayerId = activePlayerId(state),
            selectedScreenshotUrl = activeScreenshotUrl(state),
            // Позицию не дублируем в ключ: её вернёт локальный прогресс
            // (PlayerStreamHandler.loadResumePosition), иначе ключ пришлось бы переписывать
            // на каждом тике воспроизведения.
            resumeFromMs = 0L,
        )
        if (destination == activeDest) return
        // Ключ и activeDest двигаются только вместе: разъехавшись, они дадут повторный
        // NavigateToDestination со старой серией, если запись пересоздадут.
        if (!nav.isPlayerCurrent) return
        // activeDest обновляем до replace: экран пришлёт NavigateToDestination с новым ключом,
        // и loadDestination должен схлопнуться на guard, а не перезапустить загрузку.
        activeDest = destination
        nav.replacePlayer(destination)
    }

    private fun saveContinueTarget(state: PlayerState.State) {
        val request = playbackProgressHandler.continueTargetRequest(state) ?: return
        viewModelScope.launch {
            runSuspendCatching { playbackProgressHandler.saveContinueTarget(request) }
        }
    }

    private fun saveWatchedProgressIfNeeded(
        positionMs: Long,
        durationMs: Long,
    ) {
        val completionState = currentState
        val request = playbackProgressHandler.watchedProgressRequest(
            state = completionState,
            positionMs = positionMs,
            durationMs = durationMs,
        ) ?: return
        val nextState = sourceSelectionHandler.nextEpisode(completionState)
        viewModelScope.launch {
            runSuspendCatching {
                playbackProgressHandler.saveProgress(request)
                libraryAutoListHandler.onProgressSaved(
                    animeId = completionState.animeId,
                    sourceGraph = completionState.sourceGraph,
                    positionMs = request.snapshot.positionMs,
                    durationMs = request.snapshot.durationMs,
                )
                val nextTargetRequest =
                    if (playbackProgressHandler.shouldSuggestNextEpisodeOnWatched()) {
                        nextState?.let(playbackProgressHandler::continueTargetRequest)
                    } else {
                        null
                    }
                if (nextTargetRequest != null) {
                    playbackProgressHandler.saveContinueTarget(nextTargetRequest)
                } else {
                    playbackProgressHandler.suppressContinueWatchingDisplay(completionState)
                }
            }
        }
    }

    /**
     * Применяет выбранный пользователем источник и запускает загрузку потока.
     *
     * Смена серии, балансера или озвучки использует уже загруженный граф источников без
     * принудительного похода в `/videos`.
     */
    private fun applySourceSelection(
        state: PlayerState.State?,
        sourceScopeChanged: Boolean = false,
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
    ) {
        if (state == null) return
        if (state.isOfflinePlayback && !state.isLocalFile) {
            switchDownloadedEpisode(state)
            return
        }
        resetSourceBehaviors()
        // Новый источник/озвучка — снова можно один раз автоматически снизить качество при ошибке.
        setState { sourceStreamHandler.preparingStreamLoad(state, resumeMode).copy(qualityFallbackEpisode = null) }
        if (sourceScopeChanged) {
            displaySettings.observeActive(host)
        }
        streamLoaderHandler.loadStream(resumeMode)
    }

    private fun isActivePlaybackSource(episodeUrl: String): Boolean =
        episodeUrl.isBlank() || episodeUrl == activeIframeUrl(currentState)

    override fun onCleared() {
        resetSourceBehaviors()
        changePlayerHint.cancel()
        sourceStreamHandler.releaseStreamSessions()
        super.onCleared()
    }
}

private const val NO_LIVE_POSITION = -1L
