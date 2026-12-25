// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.feature.player

import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_alloha_blocked_error
import su.afk.yummy.tv.feature.player.resources.player_download_corrupted
import su.afk.yummy.tv.feature.player.resources.player_local_file_access_denied
import su.afk.yummy.tv.feature.player.resources.player_stream_error
import su.afk.yummy.tv.feature.player.resources.player_toast_balancer_changed
import su.afk.yummy.tv.feature.player.resources.player_toast_decoder_may_struggle
import su.afk.yummy.tv.feature.player.resources.player_toast_dubbing_changed
import su.afk.yummy.tv.feature.player.resources.player_toast_quality_fallback
import su.afk.yummy.tv.feature.player.resources.player_toast_video_enhancement_overload

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.playerDisplayName
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.settings.PlayerMobileVideoTransformSettings
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.feature.player.PlayerViewModel.Companion.CHANGE_PLAYER_HINT_DELAY_MS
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
import su.afk.yummy.tv.feature.player.handler.PlayerFinalEpisodeActionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerLibraryAutoListHandler
import su.afk.yummy.tv.feature.player.handler.PlayerOpenSubtitlesHandler
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceGraphLoadResult
import su.afk.yummy.tv.feature.player.handler.PlayerSourceSelectionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceStreamHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamLoadResult
import su.afk.yummy.tv.feature.player.handler.PlayerStreamResumeMode
import su.afk.yummy.tv.feature.player.host.PlayerChangePlayerHint
import su.afk.yummy.tv.feature.player.host.PlayerHostNavigation
import su.afk.yummy.tv.feature.player.host.PlayerSourceHost
import su.afk.yummy.tv.feature.player.host.PlayerStreamLoadRequest
import su.afk.yummy.tv.feature.player.mapper.PlayerDestinationStateMapper
import su.afk.yummy.tv.feature.player.mapper.toPlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationPolicy
import su.afk.yummy.tv.feature.player.utils.activeBalancerName
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeEpisodeSource
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.activePlayerId
import su.afk.yummy.tv.feature.player.utils.activeQuality
import su.afk.yummy.tv.feature.player.utils.activeScreenshotUrl
import su.afk.yummy.tv.feature.player.utils.activeVideoId
import su.afk.yummy.tv.feature.player.utils.adaptiveLimitLabel
import su.afk.yummy.tv.feature.player.utils.adaptiveQualityActive
import su.afk.yummy.tv.feature.player.utils.artworkSource
import su.afk.yummy.tv.feature.player.utils.displayedBalancerIndices
import su.afk.yummy.tv.feature.player.utils.globalDubbingNames
import su.afk.yummy.tv.feature.player.utils.isAudioOutputErrorCode
import su.afk.yummy.tv.feature.player.utils.isDecoderErrorCode
import su.afk.yummy.tv.feature.player.utils.isDreamerscastMaster
import su.afk.yummy.tv.feature.player.utils.isServerTimeout
import su.afk.yummy.tv.feature.player.utils.lowerQualityLabel
import su.afk.yummy.tv.feature.player.utils.preferredQualityForLabel
import su.afk.yummy.tv.feature.player.utils.qualityHeight
import su.afk.yummy.tv.feature.player.utils.streamQualities
import su.afk.yummy.tv.feature.player.utils.switchServer
import su.afk.yummy.tv.feature.player.utils.withResolveDetail
import su.afk.yummy.tv.feature.player.utils.withResolveStep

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
    private var decoderStruggleWarned = false
    private var sourceGraphJob: Job? = null
    private var extractionJob: Job? = null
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

    private val host = object : PlayerSourceHost {
        override val state: PlayerState.State get() = liveState
        override val scope: CoroutineScope get() = viewModelScope
        override val changePlayerHint: PlayerChangePlayerHint get() = this@PlayerViewModel.changePlayerHint

        override fun update(reducer: PlayerState.State.() -> PlayerState.State) = setState(reducer)

        override fun loadStream(request: PlayerStreamLoadRequest) = this@PlayerViewModel.loadStream(
            resumeMode = request.resumeMode,
            refreshSourcesOnFailure = request.refreshSourcesOnFailure,
            selectedQualityOverride = request.selectedQualityOverride,
            forceRefresh = request.forceRefresh,
        )

        override fun refreshSourcesAndReloadStream() = refreshSourceGraphThenLoadStream(
            forceRefresh = true,
            selectedQualityOverride = currentState.selectedQuality,
        )

        override fun cancelStreamLoad() {
            extractionJob?.cancel()
        }

        override fun invalidateStreamCache() =
            sourceStreamHandler.invalidateStreamCache(activeIframeUrl(currentState))

        override fun streamErrorMessage(): String =
            sourceStreamHandler.playbackErrorMessage(strings.getString(Res.string.player_stream_error))

        override fun allohaBlockedErrorMessage(): String =
            strings.getString(Res.string.player_alloha_blocked_error)
    }

    /**
     * В адаптивном master выбранное качество — только потолок для ABR, поток не пересоздаётся. Пользователь
     * поднял лимит — поднимаем потолок сразу, а не ждём, пока адаптация сама решит повысить (это десятки секунд).
     */
    private fun raiseMasterCeiling(state: PlayerState.State, ceiling: Int, positionMs: Long) {
        if (!adaptiveQualityActive(state)) return
        val qualities = streamQualities(state)
        if (!state.streamUrl.isDreamerscastMaster()) return
        val target = adaptiveLimitLabel(qualities.keys, ceiling) ?: return
        if ((target.qualityHeight() ?: 0) > (activeQuality(state)?.qualityHeight() ?: 0)) {
            onEvent(PlayerState.Event.QualitySelected(target, positionMs, auto = true))
        }
    }

    /**
     * Повторный выбор текущей озвучки: источник с выбором пользователя («Поиск торрента») показывает его заново,
     * остальные источники продолжают воспроизведение без разрыва.
     */
    private fun reselectCurrentDubbing(index: Int, currentPosMs: Long) {
        if (globalDubbingNames(currentState).getOrNull(index) != activeDubbingName(currentState)) return
        if (!sourceStreamHandler.forgetSourceSelection(activeIframeUrl(currentState))) return
        val position = currentPosMs.coerceAtLeast(0L)
        defaultSource.reset()
        setState { copy(resumeFromMs = position, playbackPositionMs = position, retryKey = retryKey + 1) }
        loadStream(refreshSourcesOnFailure = true, forceRefresh = true)
    }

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
            loadSourceGraph()
            loadStream()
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
        sourceGraphJob?.cancel()
        // Онлайн-резолв прежней серии: без отмены он дописал бы своё поверх офлайн/локального потока
        // (loadStream() отменяет его сам, а загруженная и локальная ветки его не вызывают).
        extractionJob?.cancel()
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
            loadSourceGraph()
            loadStream()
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
                    loadStream(refreshSourcesOnFailure = true, forceRefresh = true)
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

            is PlayerState.Event.PlaybackError -> {
                if (currentState.servers != null && event.isServerTimeout() &&
                    changeServer(null, event.positionMs)
                ) {
                    return
                }
                if (activeSourceBehavior()?.onPlaybackError(event) == true) return
                // Тихие ретраи исчерпаны (или offline) — сейчас юзеру показывается окно
                // «повторить/сменить». Логируем именно здесь, а не на каждую ошибку плеера,
                // чтобы не репортить транзиентные сбои, которые сами починились ретраем.
                // После перезагрузки источника ошибка может прилететь до seek'а на позицию
                // (currentPosition = 0) — тогда берём последнюю известную позицию.
                val errorPositionMs = event.positionMs.takeIf { it > 0L }
                    ?: currentState.playbackPositionMs
                if (event.errorCode.isDecoderErrorCode()) {
                    // Декодер устройства — не баг приложения: обычное событие, не non-fatal.
                    analytics.eventDecoderError(
                        state = currentState,
                        message = event.message,
                        errorCode = event.errorCode,
                        errorType = event.errorType,
                        positionMs = errorPositionMs,
                        errorCause = event.cause,
                    )
                } else if (event.errorCode.isAudioOutputErrorCode()) {
                    // Сбой AudioTrack (AudioFlinger / HDMI-выход устройства) — не баг приложения:
                    // обычное событие, не non-fatal.
                    analytics.eventAudioOutputError(
                        state = currentState,
                        message = event.message,
                        errorCode = event.errorCode,
                        errorType = event.errorType,
                        positionMs = errorPositionMs,
                        errorCause = event.cause,
                    )
                } else {
                    analytics.eventPlaybackError(
                        state = currentState,
                        message = event.message,
                        errorCode = event.errorCode,
                        errorType = event.errorType,
                        positionMs = errorPositionMs,
                        retryAttempts = defaultSource.retryAttempts,
                        errorCause = event.cause,
                        sourceRefreshes = defaultSource.sourceRefreshes,
                        iframeChanged = defaultSource.iframeChanged,
                        hostFailovers = defaultSource.hostFailovers,
                        throwable = event.throwable,
                    )
                }
                defaultSource.reset()
                changePlayerHint.cancel()
                // Скачанная серия читается без сети: ошибка тут — битый или неполный кэш, а не плеер.
                // Локальный content:// с SecurityException — истёк временный грант от файлового менеджера.
                val errorMessage = when {
                    currentState.isOfflinePlayback && !currentState.isLocalFile ->
                        strings.getString(Res.string.player_download_corrupted)

                    currentState.isLocalFile && event.errorType == PlayerAnalytics.SECURITY_EXCEPTION_TYPE ->
                        strings.getString(Res.string.player_local_file_access_denied)

                    else ->
                        sourceStreamHandler.playbackErrorMessage(
                            message = event.message,
                            errorCode = event.errorCode,
                        )
                }
                // Понижение качества видео не починит сбой AudioTrack на устройстве.
                val fallbackQuality = if (event.errorCode.isAudioOutputErrorCode()) null else qualityFallbackTarget()
                if (fallbackQuality != null) {
                    // Ретраи исчерпаны, а качеством ниже поток может пойти: пробуем его сами,
                    // иначе при обычной (не декодерной) ошибке видео просто недоступно.
                    // Метка «качество выбрано вручную» из ChangeQualityAfterError здесь нужна:
                    // адаптация не должна тут же вернуть качество, на котором поток упал.
                    setState { copy(qualityFallbackEpisode = activeEpisode(currentState)) }
                    setEffect(
                        PlayerState.Effect.ShowToast(
                            strings.getString(Res.string.player_toast_quality_fallback, fallbackQuality),
                        ),
                    )
                    analytics.eventQualityAutoFallback(
                        animeId = currentState.animeId,
                        animeName = currentState.animeTitle,
                        fromQuality = activeQuality(currentState),
                        quality = fallbackQuality,
                    )
                    reloadWithQuality(fallbackQuality, errorPositionMs)
                    return
                }
                setState {
                    copy(
                        streamUrl = null,
                        streamFailoverHost = null,
                        isPlaybackRecovering = false,
                        decoderErrorMessage = errorMessage.takeIf {
                            event.errorCode.isDecoderErrorCode() && !isOfflinePlayback
                        },
                        playerError = errorMessage,
                        showChangePlayerHint = false,
                    )
                }
            }

            is PlayerState.Event.PlaybackEndedWithError -> {
                analytics.eventEndOfStreamError(
                    state = currentState,
                    errorCode = event.errorCode,
                    message = event.message,
                    errorCause = event.cause,
                    positionMs = event.positionMs,
                    durationMs = event.durationMs,
                )
                // Конец эпизода уже обрабатывает UI; тихие ретраи этого потока ему только мешают.
                sourceBehaviors.forEach { it.reset() }
                changePlayerHint.cancel()
            }

            is PlayerState.Event.PlaybackStalled -> {
                if (!changeServer(null, currentState.playbackPositionMs)) {
                    val handled = activeSourceBehavior()?.onPlaybackStalled() == true
                    if (!handled && event.hasCdnMirrors) {
                        changePlayerHint.cancel()
                        setState {
                            copy(
                                playerError = strings.getString(Res.string.player_stream_error),
                                isPlaybackRecovering = false,
                                showChangePlayerHint = false,
                            )
                        }
                    }
                }
            }

            PlayerState.Event.PlaybackReady -> {
                sourceBehaviors.forEach { it.onPlaybackReady() }
                if (currentState.qualityFallbackEpisode != null) {
                    setState { copy(qualityFallbackEpisode = null) }
                }
                if (currentState.isPlaybackRecovering && sourceBehaviors.none { it.isRecovering }) {
                    (activeSourceBehavior() ?: defaultSource).onPlaybackRecovered()
                    setState { copy(isPlaybackRecovering = false) }
                }
            }

            PlayerState.Event.PrevEpisode -> {
                openSubtitlesHandler.resetForNewEpisode(host)
                analytics.eventPrevEpisode(currentState.animeId, animeName = currentState.animeTitle)
                applySourceSelection(
                    sourceSelectionHandler.previousEpisode(currentState),
                    resumeMode = PlayerStreamResumeMode.SelectedSourceOnly,
                    refreshSourcesAlongsideStream = true,
                )
            }

            is PlayerState.Event.EpisodeSelected -> {
                openSubtitlesHandler.resetForNewEpisode(host)
                val nextState = sourceSelectionHandler.selectEpisode(currentState, event.number)
                applySourceSelection(
                    nextState,
                    sourceScopeChanged = true,
                    resumeMode = PlayerStreamResumeMode.SelectedSourceOnly,
                    refreshSourcesAlongsideStream = true,
                )
                nextState?.let(::saveContinueTarget)
            }

            is PlayerState.Event.NextEpisode -> {
                val nextInDubbing = sourceSelectionHandler.nextEpisode(currentState)
                // С кнопки управления и в конце серии в другую озвучку молча не уходим:
                // спрашиваем диалогом со списком источников.
                val asksForSource = event.source == PlayerNextEpisodeSource.Controls ||
                    event.source == PlayerNextEpisodeSource.EpisodeEnd
                if (nextInDubbing == null && asksForSource) {
                    setEffect(
                        PlayerState.Effect.ShowNextEpisodeUnavailable(
                            currentState.toPlayerNextEpisodeUnavailable(),
                        ),
                    )
                    return
                }
                openSubtitlesHandler.resetForNewEpisode(host)
                analytics.eventNextEpisode(currentState, event.source)
                val nextState = nextInDubbing
                    ?: sourceSelectionHandler.nextEpisodeInOtherDubbing(currentState)
                applySourceSelection(
                    nextState,
                    sourceScopeChanged = true,
                    resumeMode = PlayerStreamResumeMode.SelectedSourceOnly,
                    refreshSourcesAlongsideStream = true,
                )
                nextState?.let(::saveContinueTarget)
            }

            is PlayerState.Event.NextEpisodeSourceSelected -> {
                openSubtitlesHandler.resetForNewEpisode(host)
                analytics.eventNextEpisode(currentState, PlayerNextEpisodeSource.UnavailableDialog)
                val nextState = sourceSelectionHandler.nextEpisodeFromSource(currentState, event.selection)
                applySourceSelection(
                    nextState,
                    sourceScopeChanged = true,
                    resumeMode = PlayerStreamResumeMode.SelectedSourceOnly,
                    refreshSourcesAlongsideStream = true,
                )
                saveContinueTarget(nextState)
            }

            is PlayerState.Event.EpisodeCompleted -> {
                if (!isActivePlaybackSource(event.episodeUrl)) return
                playbackProgressHandler.reportEpisodeFullyCompleted(
                    state = currentState,
                    positionMs = event.positionMs,
                    durationMs = event.durationMs,
                )
                saveWatchedProgressIfNeeded(event.positionMs, event.durationMs)
            }

            // Сессии закрываются только при реальной смене источника: повторный выбор текущей
            // озвучки/балансера (handler вернул null) не должен рвать идущее воспроизведение.
            is PlayerState.Event.DubbingSelected -> {
                val nextState = sourceSelectionHandler.selectDubbing(
                    state = currentState,
                    index = event.index,
                    currentPosMs = event.currentPosMs,
                ) ?: run {
                    reselectCurrentDubbing(event.index, event.currentPosMs)
                    return
                }
                analytics.eventDubbingSelected(
                    state = currentState,
                    index = event.index,
                    positionMs = event.currentPosMs,
                )
                setEffect(
                    PlayerState.Effect.ShowToast(
                        strings.getString(Res.string.player_toast_dubbing_changed, activeDubbingName(nextState)),
                    ),
                )
                applySourceSelection(nextState, sourceScopeChanged = true)
            }

            is PlayerState.Event.BalancerSelected -> {
                val balancerIndex = displayedBalancerIndices(currentState)
                    .getOrNull(event.index) ?: return
                val nextState = sourceSelectionHandler.selectBalancer(
                    state = currentState,
                    index = balancerIndex,
                    currentPosMs = event.currentPosMs,
                ) ?: return
                analytics.eventBalancerSelected(
                    state = currentState,
                    index = balancerIndex,
                    positionMs = event.currentPosMs,
                )
                setEffect(
                    PlayerState.Effect.ShowToast(
                        strings.getString(
                            Res.string.player_toast_balancer_changed,
                            activeBalancerName(nextState).playerDisplayName(),
                        ),
                    ),
                )
                applySourceSelection(nextState, sourceScopeChanged = true)
            }

            is PlayerState.Event.ServerSelected -> changeServer(event.server, event.currentPosMs)

            is PlayerState.Event.QualitySelected -> {
                val pinCurrent = !event.auto && currentState.streamUrl.isDreamerscastMaster() &&
                    adaptiveQualityActive(currentState)
                if (!pinCurrent && event.quality == activeQuality(currentState)) return
                // Ответ на уже отменённую адаптацией ситуацию: пользователь успел выбрать вручную.
                if (event.auto && !adaptiveQualityActive(currentState)) return
                analytics.eventQualitySelected(currentState.animeId, event.quality, animeName = currentState.animeTitle)
                val position = event.currentPosMs.coerceAtLeast(0L)
                analytics.debugLog {
                    "Quality selected ${activeQuality(currentState)} -> ${event.quality} auto=${event.auto} " +
                        "positionMs=$position"
                }
                allohaSource.onQualitySelected(event.quality)
                setState {
                    copy(
                        selectedQuality = event.quality,
                        resumeFromMs = position,
                        playbackPositionMs = position,
                        manualQualityEpisode = if (event.auto) {
                            manualQualityEpisode
                        } else {
                            activeEpisode(currentState)
                        },
                    )
                }
            }

            is PlayerState.Event.ChangeQualityAfterError -> {
                analytics.eventDecoderQualityChanged(
                    animeId = currentState.animeId,
                    animeName = currentState.animeTitle,
                    fromQuality = activeQuality(currentState),
                    quality = event.quality,
                )
                reloadWithQuality(event.quality, event.currentPosMs)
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

            is PlayerState.Event.AdaptiveQualityLimitSelected -> {
                val limit = preferredQualityForLabel(event.quality) ?: return
                preferences.setAdaptiveLimit(host, limit)
                // Текущее качество выше нового лимита: понижаем сразу, а не при следующей оценке.
                val ceiling = limit.height ?: QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT
                val active = activeQuality(currentState)
                val target = adaptiveLimitLabel(streamQualities(currentState).keys, ceiling)
                if (target != null && (active?.qualityHeight() ?: 0) > ceiling) {
                    onEvent(PlayerState.Event.QualitySelected(target, event.currentPosMs, auto = true))
                } else {
                    raiseMasterCeiling(currentState, ceiling, event.currentPosMs)
                }
            }

            is PlayerState.Event.AdaptiveQualityLimitBestSelected -> {
                preferences.setAdaptiveLimit(host, PreferredVideoQuality.BEST)
                raiseMasterCeiling(
                    currentState,
                    QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT,
                    currentState.playbackPositionMs,
                )
            }

            is PlayerState.Event.AdaptiveQualityToggled ->
                preferences.setAdaptiveQuality(host, event.enabled)

            is PlayerState.Event.VolumeStabilizationToggled ->
                preferences.setVolumeStabilization(host, event.enabled)

            PlayerState.Event.VideoEnhancementOverloaded -> {
                if (currentState.videoEnhancementMode != VideoEnhancementMode.OFF) {
                    setEffect(
                        PlayerState.Effect.ShowToast(
                            message = strings.getString(Res.string.player_toast_video_enhancement_overload),
                            long = true,
                        ),
                    )
                    preferences.setVideoEnhancementMode(host, VideoEnhancementMode.OFF)
                }
            }

            PlayerState.Event.DecoderMayStruggle -> {
                // Одно предупреждение на экран плеера: смена серии/качества не должна повторять его.
                if (decoderStruggleWarned) return
                decoderStruggleWarned = true
                setEffect(PlayerState.Effect.ShowToast(strings.getString(Res.string.player_toast_decoder_may_struggle)))
            }

            is PlayerState.Event.VideoEnhancementModeSelected ->
                preferences.setVideoEnhancementMode(host, event.mode)

            is PlayerState.Event.SpeedSelected -> {
                val speed = event.speed.coerceAtLeast(0.1f)
                if (speed == currentState.selectedSpeed) return
                analytics.eventSpeedSelected(currentState.animeId, speed, animeName = currentState.animeTitle)
                setState { copy(selectedSpeed = speed) }
                preferences.savePlaybackSpeed(host, speed)
            }

            is PlayerState.Event.ResizeModeSelected -> {
                if (event.mode == currentState.resizeMode) return
                analytics.eventResizeModeSelected(currentState.animeId, event.mode, animeName = currentState.animeTitle)
                displaySettings.selectResizeMode(host, event.mode)
            }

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
                if (!isActivePlaybackSource(event.episodeUrl)) return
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
                            positionMs = snapshot.positionMs,
                            durationMs = snapshot.durationMs,
                        )
                    }
                }
            }
        }
    }

    /**
     * Качество ниже текущего, на которое стоит перейти после ошибки воспроизведения, или `null`:
     * нет качества ниже, оффлайн/нет сети, либо в этой серии такой шаг уже был.
     */
    private fun qualityFallbackTarget(): String? {
        val state = currentState
        if (state.isOfflinePlayback || state.qualityFallbackEpisode == activeEpisode(state)) return null
        if (connectivity.isOffline.value) return null
        return lowerQualityLabel(streamQualities(state).keys, activeQuality(state))
    }

    /** Поведение, которое принимает решения по ошибкам и ретраям текущего источника. */
    private fun activeSourceBehavior(): PlayerSourceBehavior? =
        sourceBehaviors.firstOrNull { it.handles(currentState) }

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
    private fun changeServer(server: String?, positionMs: Long): Boolean {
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
    private fun loadLocalFileDestination(uri: String, title: String) {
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

    private fun saveWatchedProgressIfNeeded(positionMs: Long, durationMs: Long) {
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

    /** Перезагружает поток на качестве [quality] с позиции [positionMs] (после ошибки воспроизведения). */
    private fun reloadWithQuality(quality: String, positionMs: Long) {
        val position = positionMs.coerceAtLeast(0L)
        allohaSource.onQualitySelected(quality)
        defaultSource.reset()
        setState {
            copy(
                selectedQuality = quality,
                resumeFromMs = position,
                playbackPositionMs = position,
                manualQualityEpisode = activeEpisode(currentState),
                retryKey = retryKey + 1,
            )
        }
        loadStream(
            refreshSourcesOnFailure = true,
            selectedQualityOverride = quality,
            forceRefresh = true,
        )
    }

    /**
     * Применяет выбранный пользователем источник и запускает загрузку потока.
     *
     * Переключение серии параллельно со стартом потока обновляет `/videos`: поток не ждёт сеть,
     * а если после обновления активный iframe изменится, [loadSourceGraph] перезапустит загрузку.
     * Устаревший iframe, на котором resolve упал, и так уводит в обновление графа через
     * [PlayerStreamLoadResult.RefreshSources]. Смена балансера или озвучки использует уже
     * загруженный граф источников.
     */
    private fun applySourceSelection(
        state: PlayerState.State?,
        sourceScopeChanged: Boolean = false,
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        refreshSourcesAlongsideStream: Boolean = false,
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
        loadStream(resumeMode)
        if (refreshSourcesAlongsideStream) {
            loadSourceGraph(forceRefreshVideos = true, resumeMode = resumeMode)
        }
    }

    private fun isActivePlaybackSource(episodeUrl: String): Boolean =
        episodeUrl.isBlank() || episodeUrl == activeIframeUrl(currentState)

    /** Обновляет граф источников из сети и один раз запускает получение потока. */
    private fun refreshSourceGraphThenLoadStream(
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        forceRefresh: Boolean = false,
        selectedQualityOverride: String? = null,
    ) {
        loadSourceGraph(
            forceRefreshVideos = true,
            loadStreamOnFailure = true,
            loadStreamAfterRefresh = true,
            resumeMode = resumeMode,
            refreshStreamOnFailure = false,
            streamForceRefresh = forceRefresh,
            streamQualityOverride = selectedQualityOverride,
        )
    }

    /**
     * Запускает загрузку графа источников и применяет результат handler-а к состоянию экрана.
     *
     * Устаревший результат от прошлой серии не применится: [loadDestination] отменяет [sourceGraphJob].
     */
    private fun loadSourceGraph(
        forceRefreshVideos: Boolean = false,
        loadStreamOnFailure: Boolean = false,
        loadStreamAfterRefresh: Boolean = false,
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        refreshStreamOnFailure: Boolean = !forceRefreshVideos,
        streamForceRefresh: Boolean = false,
        streamQualityOverride: String? = null,
    ) {
        sourceGraphJob?.cancel()
        sourceGraphJob = viewModelScope.launch {
            when (
                val result = sourceStreamHandler.loadSourceGraph(
                    state = currentState,
                    forceRefreshVideos = forceRefreshVideos,
                    loadStreamOnFailure = loadStreamOnFailure,
                    loadStreamAfterRefresh = loadStreamAfterRefresh,
                    resumeMode = resumeMode,
                    refreshStreamOnFailure = refreshStreamOnFailure,
                )
            ) {
                PlayerSourceGraphLoadResult.Ignore -> Unit

                is PlayerSourceGraphLoadResult.LoadStream -> {
                    loadStream(
                        resumeMode = result.resumeMode,
                        refreshSourcesOnFailure = result.refreshSourcesOnFailure,
                        selectedQualityOverride = streamQualityOverride,
                        forceRefresh = streamForceRefresh,
                    )
                }

                is PlayerSourceGraphLoadResult.SourceGraph -> {
                    val previousIframeUrl = activeIframeUrl(currentState)
                    setState {
                        sourceStreamHandler.applySourceGraph(
                            state = this,
                            sourceGraph = result.sourceGraph,
                        )
                    }
                    displaySettings.observeActive(host)
                    if (
                        result.loadStreamAfterRefresh ||
                        activeIframeUrl(currentState) != previousIframeUrl
                    ) {
                        loadStream(
                            resumeMode = result.resumeMode,
                            refreshSourcesOnFailure = result.refreshStreamOnFailure,
                            selectedQualityOverride = streamQualityOverride,
                            forceRefresh = streamForceRefresh,
                        )
                    }
                }
            }
        }
    }

    /**
     * Запускает получение потока для активного источника.
     *
     * Первая ошибка resolve может запросить принудительное обновление источников; повтор отключает
     * этот флаг, чтобы последующие ошибки показались пользователю без бесконечного цикла.
     */
    private fun loadStream(
        resumeMode: PlayerStreamResumeMode = PlayerStreamResumeMode.PreserveCurrent,
        refreshSourcesOnFailure: Boolean = true,
        selectedQualityOverride: String? = null,
        forceRefresh: Boolean = false,
    ) {
        if (resumeMode == PlayerStreamResumeMode.SelectedSourceOnly) {
            pendingDestinationResumeMs = null
        }
        extractionJob?.cancel()
        extractionJob = viewModelScope.launch {
            val preserveStreamDuringRecovery = sourceBehaviors.any { it.keepsStreamWhileResolving() }
            val wasAlreadyResolving = currentState.streamUrl == null &&
                currentState.playerError == null &&
                currentState.kodikBlockedError == null
            val hintTimerAlreadyRunning = wasAlreadyResolving && changePlayerHint.isRunning
            if (!hintTimerAlreadyRunning && !preserveStreamDuringRecovery) {
                startChangePlayerHintTimer()
            }
            val canPreserveCurrent = resumeMode == PlayerStreamResumeMode.PreserveCurrent
            val stateResumeMs = sourceBehaviors
                .firstNotNullOfOrNull { it.recoveryResumePositionMs() }
                ?.takeIf { canPreserveCurrent }
                ?: liveState.playbackPositionMs.takeIf { canPreserveCurrent && it > 0L }
                ?: liveState.resumeFromMs.takeIf { canPreserveCurrent && it > 0L }
            val destinationResumeMs = pendingDestinationResumeMs.takeIf { canPreserveCurrent }
            setState {
                sourceStreamHandler.preparingStreamResolve(
                    state = this,
                    preserveCurrentStream = preserveStreamDuringRecovery,
                )
            }
            val resolveStartedAtMs = currentEpochMillis()
            val s = currentState
            // Переход на другой источник: сокет и отчёты Alloha больше не нужны. Новая Alloha-сессия
            // сама заменяет прошлую, поэтому закрываем только при уходе с Alloha.
            if (!allohaSource.handles(s)) sourceStreamHandler.releaseStreamSessions()
            val pendingResume = s.dubbingResumeMs.takeIf { canPreserveCurrent && it > 0L }
                ?: destinationResumeMs
                ?: stateResumeMs
            when (
                val result = sourceStreamHandler.resolveStream(
                    state = s,
                    pendingResume = pendingResume,
                    destinationResumeMs = destinationResumeMs,
                    resumeMode = resumeMode,
                    refreshSourcesOnFailure = refreshSourcesOnFailure,
                    selectedQualityOverride = selectedQualityOverride,
                    forceRefresh = forceRefresh,
                    retryAttempts = sourceBehaviors.maxOfOrNull { it.retryAttempts } ?: 0,
                    positionMs = { liveState.playbackPositionMs },
                    durationMs = { liveState.playbackDurationMs },
                    onStatus = { status ->
                        setState { withResolveStep(status, currentEpochMillis() - resolveStartedAtMs) }
                    },
                    onDetail = { detail ->
                        setState { withResolveDetail(detail, currentEpochMillis() - resolveStartedAtMs) }
                    },
                )
            ) {
                is PlayerStreamLoadResult.RefreshSources -> {
                    refreshSourceGraphThenLoadStream(result.resumeMode)
                }

                is PlayerStreamLoadResult.State -> applyResolvedStream(result)
            }
        }
    }

    private suspend fun applyResolvedStream(result: PlayerStreamLoadResult.State) {
        val resolveFailed = result.state.playerError != null ||
            result.state.kodikBlockedError != null
        if (resolveFailed && sourceBehaviors.any { it.retriesFailedResolve() }) return
        // Все поведения должны закрыть своё восстановление, поэтому не any { }.
        val completedRecovery = sourceBehaviors.fold(false) { completed, behavior ->
            behavior.onStreamResolved(result, resolveFailed) || completed
        }
        if (result.consumedDestinationResume) {
            pendingDestinationResumeMs = null
        }
        changePlayerHint.cancel()
        setState {
            copy(
                streamUrl = result.state.streamUrl,
                streamHeaders = result.state.streamHeaders,
                servers = result.state.servers,
                streamQualityMap = result.state.streamQualityMap,
                selectedQuality = result.state.selectedQuality,
                streamFailoverHost = result.state.streamFailoverHost,
                streamSourceLabel = result.state.streamSourceLabel,
                allohaAudioTracks = result.state.allohaAudioTracks,
                selectedAllohaAudioId = result.state.selectedAllohaAudioId,
                allohaSubtitles = result.state.allohaSubtitles,
                selectedAllohaSubtitleIndex = result.state.selectedAllohaSubtitleIndex,
                playerError = result.state.playerError,
                kodikBlockedError = result.state.kodikBlockedError,
                resumeFromMs = result.state.resumeFromMs,
                dubbingResumeMs = result.state.dubbingResumeMs,
                retryKey = if (completedRecovery && !resolveFailed) {
                    retryKey + 1
                } else {
                    retryKey
                },
                isPlaybackRecovering = completedRecovery && !resolveFailed,
                showChangePlayerHint = false,
                resolveStatus = null,
                resolveLog = persistentListOf(),
            )
        }
        if (resolveFailed) return
        if (completedRecovery) {
            // Тихий повтор уже получил новую ссылку, но плеер может снова зависнуть на загрузке
            // (узел не отвечает): сторож срабатывает один раз на заход в буферизацию и больше не
            // придёт, а таймер подсказки выше сброшен. Без этого юзер остаётся с голым спиннером.
            changePlayerHint.start(CHANGE_PLAYER_HINT_DELAY_MS) { currentState.isPlaybackRecovering }
        }
        syncBackStackDestination()
        sourceBehaviors.forEach { it.afterStreamApplied(result) }
    }

    /** Показывает подсказку "сменить плеер" в UI, если поток не резолвится дольше [CHANGE_PLAYER_HINT_DELAY_MS]. */
    private fun startChangePlayerHintTimer() {
        changePlayerHint.cancel()
        setState { copy(showChangePlayerHint = false) }
        changePlayerHint.start(CHANGE_PLAYER_HINT_DELAY_MS)
    }

    override fun onCleared() {
        resetSourceBehaviors()
        changePlayerHint.cancel()
        sourceStreamHandler.releaseStreamSessions()
        super.onCleared()
    }

    private companion object {
        private const val CHANGE_PLAYER_HINT_DELAY_MS = 10_000L
    }
}

private const val NO_LIVE_POSITION = -1L
