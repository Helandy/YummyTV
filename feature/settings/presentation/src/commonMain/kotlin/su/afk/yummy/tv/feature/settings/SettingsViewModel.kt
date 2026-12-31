package su.afk.yummy.tv.feature.settings

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.DetailsSectionConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.yani.YaniQuotaTracker
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.utils.system.CacheStorageReport
import su.afk.yummy.tv.domain.account.usecase.ApplyYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.CreateYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.GetYaniDevAppsUseCase
import su.afk.yummy.tv.domain.account.usecase.RefreshYaniQuotaUseCase
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.library.GuestLibraryTransferPromptTrigger
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.settings.handler.SettingsStorageHandler
import su.afk.yummy.tv.feature.settings.handler.SettingsTorrentHandler
import su.afk.yummy.tv.feature.settings.handler.SettingsUpdatesHandler
import su.afk.yummy.tv.feature.settings.handler.SettingsYaniDevAppsHandler
import su.afk.yummy.tv.feature.settings.mapper.withSettingsSnapshot
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.settings.utils.movedDetailsSection
import su.afk.yummy.tv.feature.settings.utils.movedHomeBlock
import su.afk.yummy.tv.feature.settings.utils.movedLibraryTab
import su.afk.yummy.tv.feature.settings.utils.toggledDetailsSection
import su.afk.yummy.tv.feature.settings.utils.toggledHomeBlock
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class SettingsViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val accountNavigator: IAccountNavigator,
    private val libraryNavigator: ILibraryNavigator,
    private val settingsStore: SettingsStore,
    private val clientPreferences: ClientPreferencesRepository,
    private val appClock: AppClock,
    private val episodePushSettingsStore: EpisodePushSettingsStore,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val initialMode: AppInterfaceMode,
    private val selectMode: (AppInterfaceMode) -> Unit,
    private val volumeSupported: Boolean,
    private val initialLanguage: AppInterfaceLanguage,
    private val selectLanguage: (AppInterfaceLanguage) -> Unit,
    private val channelBrowsable: StateFlow<Boolean>,
    private val requestChannel: () -> Unit,
    private val analytics: SettingsAnalytics,
    private val observeVideoExportDestination: ObserveVideoExportDestinationUseCase,
    private val selectVideoExportDestination: SelectVideoExportDestinationUseCase,
    private val setVideoDownloadWifiOnly: SetVideoDownloadWifiOnlyUseCase,
    private val inspectStorage: suspend () -> CacheStorageReport,
    private val purgeCaches: suspend () -> Unit,
    private val clearImages: suspend () -> Unit,
    private val shareDump: suspend () -> String,
    private val saveDump: suspend () -> String,
    private val checkAppUpdate: CheckAppUpdateUseCase,
    private val versionSupportChecker: VersionSupportChecker,
    private val getAppReleaseHistory: GetAppReleaseHistoryUseCase,
    private val analyticsDeviceIdProvider: AnalyticsDeviceIdProvider,
    private val torrServerChecker: TorrServerChecker?,
    private val versionName: String,
    private val createYaniDevApp: CreateYaniDevAppUseCase? = null,
    private val getYaniDevApps: GetYaniDevAppsUseCase? = null,
    private val applyYaniDevApp: ApplyYaniDevAppUseCase? = null,
    private val deleteYaniDevApp: DeleteYaniDevAppUseCase? = null,
    private val refreshYaniQuota: RefreshYaniQuotaUseCase? = null,
    private val yaniQuotaTracker: YaniQuotaTracker? = null,
    private val guestLibraryTransferTrigger: GuestLibraryTransferPromptTrigger? = null,
    private val hasGuestData: suspend () -> Boolean = { false },
    private val clearGuestData: suspend () -> Unit = {},
) : BaseViewModel<SettingsState.State, SettingsState.Event, SettingsState.Effect>() {

    override fun createInitialState() = SettingsState.State(
        interfaceMode = initialMode,
        volumeStabilizationSupported = volumeSupported,
        interfaceLanguage = initialLanguage,
        torrServerCheckAvailable = torrServerChecker != null,
    )

    private val yaniDevAppsHandler = SettingsYaniDevAppsHandler(
        scope = viewModelScope,
        settingsStore = settingsStore,
        errorHandler = errorHandler,
        createYaniDevApp = createYaniDevApp,
        getYaniDevApps = getYaniDevApps,
        applyYaniDevApp = applyYaniDevApp,
        deleteYaniDevApp = deleteYaniDevApp,
        refreshYaniQuota = refreshYaniQuota,
        yaniQuotaTracker = yaniQuotaTracker,
        currentState = { currentState },
        updateState = ::setState,
    )

    private val storageHandler = SettingsStorageHandler(
        scope = viewModelScope,
        inspectStorage = inspectStorage,
        purgeCaches = purgeCaches,
        clearImages = clearImages,
        shareDump = shareDump,
        saveDump = saveDump,
        analyticsDeviceIdProvider = analyticsDeviceIdProvider,
        selectVideoExportDestination = selectVideoExportDestination,
        hasGuestData = hasGuestData,
        clearGuestData = clearGuestData,
        currentState = { currentState },
        updateState = ::setState,
        emitEffect = ::setEffect,
    )

    private val updatesHandler = SettingsUpdatesHandler(
        scope = viewModelScope,
        nav = nav,
        settingsStore = settingsStore,
        analytics = analytics,
        checkAppUpdate = checkAppUpdate,
        versionSupportChecker = versionSupportChecker,
        getAppReleaseHistory = getAppReleaseHistory,
        versionName = versionName,
        currentState = { currentState },
        updateState = ::setState,
    )

    private val torrentHandler = SettingsTorrentHandler(
        scope = viewModelScope,
        settingsStore = settingsStore,
        analytics = analytics,
        torrServerChecker = torrServerChecker,
        currentState = { currentState },
        updateState = ::setState,
    )

    init {
        analytics.eventScreenOpened()
        yaniAuthPreferences.activeSession
            .map { it.token.isNotBlank() }
            .onEach { signedIn ->
                setState {
                    copy(
                        isYaniSignedIn = signedIn,
                        isGuestDataClearConfirmVisible = if (signedIn) isGuestDataClearConfirmVisible else false,
                    )
                }
            }
            .launchIn(viewModelScope)
        yaniQuotaTracker?.quota
            ?.onEach { quota -> setState { copy(yaniApiQuota = quota) } }
            ?.launchIn(viewModelScope)
        if (yaniQuotaTracker?.quota?.value == null && refreshYaniQuota != null) {
            yaniDevAppsHandler.scheduleQuotaRefresh(delayMs = 0L)
        }
        settingsStore.settingsSnapshot
            .onEach { snapshot ->
                setState { withSettingsSnapshot(snapshot, appClock.nowMillis()) }
            }
            .launchIn(viewModelScope)
        episodePushSettingsStore.enabled
            .onEach { enabled -> setState { copy(episodePushEnabled = enabled) } }
            .launchIn(viewModelScope)
        episodePushSettingsStore.libraryEnabled
            .onEach { enabled -> setState { copy(libraryEpisodePushEnabled = enabled) } }
            .launchIn(viewModelScope)
        appLifecycleSettingsStore.notificationPermissionRequested
            .onEach { requested -> setState { copy(notificationPermissionRequested = requested) } }
            .launchIn(viewModelScope)
        settingsStore.playerSubtitleStyle
            .onEach { style -> setState { copy(subtitleStyle = style) } }
            .launchIn(viewModelScope)
        settingsStore.yaniPasskeyAuthVisible
            .onEach { visible -> setState { copy(yaniPasskeyAuthVisible = visible) } }
            .launchIn(viewModelScope)
        settingsStore.mobilePlayerGestureTutorialDismissed
            .onEach { dismissed ->
                setState { copy(mobilePlayerGestureTutorialDismissed = dismissed) }
            }
            .launchIn(viewModelScope)
        settingsStore.tvPlayerControlsTutorialDismissed
            .onEach { dismissed ->
                setState { copy(tvPlayerControlsTutorialDismissed = dismissed) }
            }
            .launchIn(viewModelScope)
        settingsStore.onboardingToursSeen
            .map { tours -> tours.isNotEmpty() }
            .onEach { available -> setState { copy(onboardingResetAvailable = available) } }
            .launchIn(viewModelScope)
        // Запасной режим хранения сессии показываем в "О приложении": пользователю со сломанным
        // Keystore на кастомной прошивке иначе нечего сообщить в поддержку.
        yaniAuthPreferences.storageMode
            .onEach { mode ->
                setState { copy(isFallbackSessionStorage = mode == TokenStorageMode.FALLBACK) }
            }
            .launchIn(viewModelScope)
        settingsStore.saveLastSearchEnabled
            .onEach { enabled -> setState { copy(saveLastSearchEnabled = enabled) } }
            .launchIn(viewModelScope)
        settingsStore.betaUpdatesEnabled
            .onEach { enabled -> setState { copy(betaUpdatesEnabled = enabled) } }
            .launchIn(viewModelScope)
        // Только начальное значение: поля сохраняются на каждый символ, и повторное чтение потока
        // возвращало бы в состояние устаревший текст (теряются символы, курсор прыгает).
        viewModelScope.launch {
            val torrent = settingsStore.torrentSettings.first()
            setState { copy(torrent = torrent) }
        }
        settingsStore.appLogRecordingEnabled
            .onEach { enabled -> setState { copy(appLogRecordingEnabled = enabled) } }
            .launchIn(viewModelScope)
        settingsStore.playerDiagnosticsOverlayEnabled
            .onEach { enabled -> setState { copy(playerDiagnosticsOverlayEnabled = enabled) } }
            .launchIn(viewModelScope)
        channelBrowsable
            .onEach { setState { copy(isPreviewChannelBrowsable = it) } }
            .launchIn(viewModelScope)
        observeVideoExportDestination()
            .onEach { destination ->
                setState { copy(videoExportDirectoryName = destination?.displayName) }
            }
            .launchIn(viewModelScope)
        storageHandler.loadCacheStorage()
        storageHandler.loadAnalyticsDeviceId()
    }

    override fun onEvent(event: SettingsState.Event) {
        when (event) {
            SettingsState.Event.BackSelected -> nav.back()
            is SettingsState.Event.InterfaceModeSelected -> {
                if (event.mode != currentState.interfaceMode) {
                    selectMode(event.mode)
                    analytics.eventInterfaceModeSelected(event.mode)
                    setState { copy(interfaceMode = event.mode) }
                    setEffect(SettingsState.Effect.RestartApplication)
                }
            }

            is SettingsState.Event.AppThemeSelected -> viewModelScope.launch {
                analytics.eventAppThemeSelected(event.theme)
                clientPreferences.update(palette = event.theme)
            }

            is SettingsState.Event.BackgroundStyleSelected -> viewModelScope.launch {
                analytics.eventBackgroundStyleSelected(event.style)
                clientPreferences.update(background = event.style)
            }

            is SettingsState.Event.NavTransitionStyleSelected -> viewModelScope.launch {
                analytics.eventNavTransitionStyleSelected(event.style)
                settingsStore.setNavTransitionStyle(event.style)
            }

            is SettingsState.Event.MobileNavigationBarStyleSelected -> viewModelScope.launch {
                settingsStore.setMobileNavigationBarStyle(event.style)
            }

            is SettingsState.Event.PosterCardSizeSelected -> viewModelScope.launch {
                analytics.eventPosterCardSizeSelected(event.size)
                settingsStore.setPosterCardSize(event.size)
            }

            is SettingsState.Event.TitleCardLayoutSelected -> viewModelScope.launch {
                analytics.eventTitleCardLayoutSelected(event.layout)
                settingsStore.setTitleCardLayout(event.layout)
            }

            is SettingsState.Event.SeasonalThemeSelected -> viewModelScope.launch {
                settingsStore.selectSeasonalTheme(event.theme)
            }

            SettingsState.Event.SeasonalDecorationsToggled -> viewModelScope.launch {
                settingsStore.setSeasonalDecorationsEnabled(!currentState.seasonalDecorationsEnabled)
            }

            SettingsState.Event.NewEpisodesSectionToggled -> viewModelScope.launch {
                settingsStore.setHomeBlocks(
                    currentState.homeBlocks.toggledHomeBlock(HomeBlockKind.MY_NEW_EPISODES),
                )
            }

            is SettingsState.Event.NewEpisodesSourceToggled -> viewModelScope.launch {
                val current = currentState.newEpisodesSources
                settingsStore.setNewEpisodesSources(
                    if (event.source in current) current - event.source else current + event.source,
                )
            }

            SettingsState.Event.ShowCatalogTitleYearToggled -> viewModelScope.launch {
                val enabled = !currentState.showCatalogTitleYear
                analytics.eventShowCatalogTitleYearToggled(enabled)
                settingsStore.setShowCatalogTitleYear(enabled)
            }

            SettingsState.Event.ShowEpisodeFlagsToggled -> viewModelScope.launch {
                val enabled = !currentState.showEpisodeFlags
                analytics.eventShowEpisodeFlagsToggled(enabled)
                settingsStore.setShowEpisodeFlags(enabled)
            }

            SettingsState.Event.MinimalDetailsToggled -> viewModelScope.launch {
                val enabled = !currentState.minimalDetails
                analytics.eventMinimalDetailsToggled(enabled)
                settingsStore.setMinimalDetails(enabled)
            }

            SettingsState.Event.ShowLibraryTitleYearToggled -> viewModelScope.launch {
                val enabled = !currentState.showLibraryTitleYear
                analytics.eventShowLibraryTitleYearToggled(enabled)
                settingsStore.setShowLibraryTitleYear(enabled)
            }

            is SettingsState.Event.LibraryContinueWatchingCardSizeSelected ->
                viewModelScope.launch {
                    analytics.eventLibraryContinueWatchingCardSizeSelected(event.size)
                    settingsStore.setLibraryContinueWatchingCardSize(event.size)
                }

            is SettingsState.Event.PreferredVideoQualitySelected -> viewModelScope.launch {
                analytics.eventPreferredVideoQualitySelected(event.quality)
                settingsStore.setPreferredVideoQuality(event.quality)
            }

            is SettingsState.Event.PlayerBufferProfileSelected -> viewModelScope.launch {
                analytics.eventPlayerBufferProfileSelected(event.profile)
                settingsStore.setPlayerBufferProfile(event.profile)
            }

            is SettingsState.Event.BrowserUserAgentProfileSelected -> viewModelScope.launch {
                analytics.eventBrowserUserAgentProfileSelected(event.profile)
                settingsStore.setBrowserUserAgentProfile(event.profile)
            }

            is SettingsState.Event.SubtitleStyleSelected -> viewModelScope.launch {
                settingsStore.setPlayerSubtitleStyle(event.settings)
            }

            SettingsState.Event.RequestPreviewChannelBrowsable -> {
                analytics.eventRequestPreviewChannelBrowsable()
                requestChannel()
            }

            SettingsState.Event.TvViewerPickerOnStartToggled -> viewModelScope.launch {
                settingsStore.setTvViewerPickerOnStart(!currentState.tvViewerPickerOnStart)
            }

            SettingsState.Event.WatchNextToggled -> viewModelScope.launch {
                val enabled = !currentState.watchNextEnabled
                analytics.eventWatchNextToggled(enabled)
                settingsStore.setWatchNextEnabled(enabled)
            }

            SettingsState.Event.AutoSkipOpeningsEndingsToggled -> viewModelScope.launch {
                val enabled = !currentState.autoSkipOpeningsEndings
                analytics.eventAutoSkipOpeningsEndingsToggled(enabled)
                settingsStore.setAutoSkipOpeningsEndings(enabled)
            }

            is SettingsState.Event.AutoSkipDelayChanged -> viewModelScope.launch {
                analytics.eventAutoSkipDelayChanged(event.seconds)
                settingsStore.setAutoSkipDelaySeconds(event.seconds)
            }

            SettingsState.Event.ShowOpeningOnTimelineToggled -> viewModelScope.launch {
                settingsStore.setShowOpeningOnTimeline(!currentState.showOpeningOnTimeline)
            }

            SettingsState.Event.AutoPlayNextEpisodeToggled -> viewModelScope.launch {
                val enabled = !currentState.autoPlayNextEpisode
                analytics.eventAutoPlayNextEpisodeToggled(enabled)
                settingsStore.setAutoPlayNextEpisode(enabled)
            }

            is SettingsState.Event.WatchedThresholdsChanged -> viewModelScope.launch {
                analytics.eventWatchedThresholdsChanged(event.thresholds)
                settingsStore.setWatchedThresholds(event.thresholds)
            }

            is SettingsState.Event.NextEpisodeSwitchDelayChanged -> viewModelScope.launch {
                analytics.eventNextEpisodeSwitchDelayChanged(event.seconds)
                settingsStore.setNextEpisodeSwitchDelaySeconds(event.seconds)
            }

            is SettingsState.Event.PlayerControlsAutoHideChanged -> viewModelScope.launch {
                analytics.eventPlayerControlsAutoHideChanged(event.seconds)
                settingsStore.setPlayerControlsAutoHideSeconds(event.seconds)
            }

            SettingsState.Event.PictureInPictureToggled -> viewModelScope.launch {
                val enabled = !currentState.pictureInPictureEnabled
                analytics.eventPictureInPictureToggled(enabled)
                settingsStore.setPictureInPictureEnabled(enabled)
            }

            SettingsState.Event.HoldToConfirmToggled -> viewModelScope.launch {
                settingsStore.setHoldToConfirmEnabled(!currentState.holdToConfirmEnabled)
            }

            is SettingsState.Event.PlayerOrientationModeSelected -> viewModelScope.launch {
                analytics.eventPlayerOrientationModeSelected(event.mode)
                settingsStore.setPlayerOrientationMode(event.mode)
            }

            SettingsState.Event.TvPlayerVolumeKeysToggled -> viewModelScope.launch {
                val enabled = !currentState.tvPlayerVolumeKeysEnabled
                analytics.eventTvPlayerVolumeKeysToggled(enabled)
                settingsStore.setTvPlayerVolumeKeysEnabled(enabled)
            }

            SettingsState.Event.AdvancedPlayerVolumeToggled -> viewModelScope.launch {
                val enabled = !currentState.advancedPlayerVolumeEnabled
                analytics.eventAdvancedPlayerVolumeToggled(enabled)
                settingsStore.setAdvancedPlayerVolumeEnabled(enabled)
            }

            SettingsState.Event.AdaptiveVideoQualityToggled -> viewModelScope.launch {
                settingsStore.setAdaptiveVideoQualityEnabled(!currentState.adaptiveVideoQualityEnabled)
            }

            SettingsState.Event.DisableVideoEnhancementOn1080pToggled -> viewModelScope.launch {
                settingsStore.setDisableVideoEnhancementOn1080p(!currentState.disableVideoEnhancementOn1080p)
            }

            SettingsState.Event.KeepVideoEnhancementOnFrameDropsToggled -> viewModelScope.launch {
                settingsStore.setKeepVideoEnhancementOnFrameDrops(!currentState.keepVideoEnhancementOnFrameDrops)
            }

            SettingsState.Event.VolumeStabilizationToggled -> viewModelScope.launch {
                settingsStore.setVolumeStabilizationEnabled(!currentState.volumeStabilizationEnabled)
            }

            is SettingsState.Event.VideoEnhancementModeSelected -> viewModelScope.launch {
                settingsStore.setVideoEnhancementMode(event.mode)
            }

            SettingsState.Event.AudioFocusToggled -> viewModelScope.launch {
                settingsStore.setAudioFocusDisabled(!currentState.audioFocusDisabled)
            }

            SettingsState.Event.MobilePlayerGestureTutorialReset -> viewModelScope.launch {
                analytics.eventMobilePlayerGestureTutorialReset()
                settingsStore.resetMobilePlayerGestureTutorial()
            }

            SettingsState.Event.OnboardingReset -> viewModelScope.launch {
                settingsStore.resetOnboarding()
                settingsStore.resetMobilePlayerGestureTutorial()
                settingsStore.resetTvPlayerControlsTutorial()
            }

            SettingsState.Event.TvPlayerControlsTutorialReset -> viewModelScope.launch {
                analytics.eventTvPlayerControlsTutorialReset()
                settingsStore.resetTvPlayerControlsTutorial()
            }

            SettingsState.Event.SuggestNextEpisodeOnWatchedToggled -> viewModelScope.launch {
                val enabled = !currentState.suggestNextEpisodeOnWatched
                analytics.eventSuggestNextEpisodeOnWatchedToggled(enabled)
                settingsStore.setSuggestNextEpisodeOnWatched(enabled)
            }

            SettingsState.Event.AutoManageLibraryListsToggled -> viewModelScope.launch {
                val enabled = !currentState.autoManageLibraryLists
                analytics.eventAutoManageLibraryListsToggled(enabled)
                settingsStore.setAutoManageLibraryLists(enabled)
            }

            is SettingsState.Event.EpisodePushToggled -> viewModelScope.launch {
                analytics.eventEpisodePushToggled(event.enabled)
                episodePushSettingsStore.setEnabled(event.enabled)
            }

            is SettingsState.Event.LibraryEpisodePushToggled -> viewModelScope.launch {
                analytics.eventLibraryEpisodePushToggled(event.enabled)
                episodePushSettingsStore.setLibraryEnabled(event.enabled)
            }

            SettingsState.Event.NotificationPermissionRequested -> viewModelScope.launch {
                appLifecycleSettingsStore.markNotificationPermissionRequested()
            }

            is SettingsState.Event.TorrentSettingsChanged -> torrentHandler.onSettingsChanged(event.settings)
            SettingsState.Event.TorrServerCheckRequested -> torrentHandler.checkTorrServer()
            is SettingsState.Event.YaniApplicationTokenChanged -> yaniDevAppsHandler.onTokenChanged(event.token)
            SettingsState.Event.YaniApplicationTokenAutoCreateSelected -> yaniDevAppsHandler.createNewApplication()
            SettingsState.Event.YaniDevAppsToggled -> yaniDevAppsHandler.toggleDevApps()
            SettingsState.Event.YaniDevAppsRefreshRequested -> yaniDevAppsHandler.loadDevApps(forceRefresh = true)
            is SettingsState.Event.YaniDevAppApplySelected -> yaniDevAppsHandler.applySelectedApp(event.appId)
            is SettingsState.Event.YaniDevAppDeleteSelected -> yaniDevAppsHandler.deleteSelectedApp(event.appId)

            SettingsState.Event.YaniPasskeyAuthVisibleToggled -> viewModelScope.launch {
                settingsStore.setYaniPasskeyAuthVisible(!currentState.yaniPasskeyAuthVisible)
            }

            is SettingsState.Event.InterfaceLanguageSelected -> {
                if (event.language != currentState.interfaceLanguage) {
                    selectLanguage(event.language)
                    analytics.eventInterfaceLanguageSelected(event.language)
                    setState { copy(interfaceLanguage = event.language) }
                    // Локаль применяется в attachBaseContext, поэтому нужен новый процесс.
                    setEffect(SettingsState.Effect.ColdRestartApplication)
                }
            }

            is SettingsState.Event.ContentLanguageSelected -> viewModelScope.launch {
                analytics.eventContentLanguageSelected(event.language)
                clientPreferences.update(language = event.language)
            }

            is SettingsState.Event.LibraryTabMoved -> viewModelScope.launch {
                analytics.eventLibraryTabMoved(event.tab, event.direction)
                settingsStore.setLibraryTabOrder(
                    currentState.libraryTabOrder.movedLibraryTab(event.tab, event.direction),
                )
            }

            SettingsState.Event.LibraryTabOrderScreenOpened -> {
                analytics.eventLibraryTabOrderScreenOpened()
            }

            is SettingsState.Event.HomeBlockToggled -> viewModelScope.launch {
                analytics.eventHomeBlockToggled(event.block)
                settingsStore.setHomeBlocks(currentState.homeBlocks.toggledHomeBlock(event.block))
            }

            is SettingsState.Event.HomeBlockMoved -> viewModelScope.launch {
                analytics.eventHomeBlockMoved(event.block, event.direction)
                settingsStore.setHomeBlocks(
                    currentState.homeBlocks.movedHomeBlock(event.block, event.direction),
                )
            }

            SettingsState.Event.HomeBlocksScreenOpened -> {
                analytics.eventHomeBlocksScreenOpened()
            }

            SettingsState.Event.HomeBlocksSelected -> {
                nav.navigate(SettingsHomeBlocksDestination)
            }

            SettingsState.Event.HomeBlocksReset -> viewModelScope.launch {
                analytics.eventHomeBlocksReset()
                settingsStore.setHomeBlocks(HomeBlockConfig.default)
            }

            is SettingsState.Event.DetailsSectionToggled -> viewModelScope.launch {
                analytics.eventDetailsSectionToggled(event.section)
                settingsStore.setDetailsSections(currentState.detailsSections.toggledDetailsSection(event.section))
            }

            is SettingsState.Event.DetailsSectionMoved -> viewModelScope.launch {
                analytics.eventDetailsSectionMoved(event.section, event.direction)
                settingsStore.setDetailsSections(
                    currentState.detailsSections.movedDetailsSection(event.section, event.direction),
                )
            }

            SettingsState.Event.DetailsSectionsScreenOpened -> {
                analytics.eventDetailsSectionsScreenOpened()
            }

            SettingsState.Event.DetailsSectionsSelected -> {
                nav.navigate(SettingsDetailsSectionsDestination)
            }

            SettingsState.Event.DetailsSectionsReset -> viewModelScope.launch {
                analytics.eventDetailsSectionsReset()
                settingsStore.setDetailsSections(DetailsSectionConfig.default)
            }

            SettingsState.Event.LibraryTabOrderSelected -> {
                nav.navigate(SettingsLibraryTabOrderDestination)
            }

            SettingsState.Event.LibraryTabOrderReset -> viewModelScope.launch {
                analytics.eventLibraryTabOrderReset()
                settingsStore.setLibraryTabOrder(SettingsStore.defaultLibraryTabOrder)
            }

            is SettingsState.Event.CategorySelected -> {
                nav.navigate(SettingsCategoryDestination(event.category))
            }

            SettingsState.Event.LoginOnTvSelected -> {
                nav.navigate(accountNavigator.getLocalAuthDest())
            }

            SettingsState.Event.ListTransferSelected -> {
                nav.navigate(libraryNavigator.getListTransferDest())
            }

            SettingsState.Event.GuestLibraryTransferSelected -> {
                guestLibraryTransferTrigger?.requestPrompt()
            }

            SettingsState.Event.ClearGuestDataRequested -> storageHandler.requestClearGuestData()
            SettingsState.Event.ClearGuestDataConfirmed -> storageHandler.confirmClearGuestData()
            SettingsState.Event.ClearGuestDataDismissed -> {
                setState { copy(isGuestDataClearConfirmVisible = false) }
            }

            SettingsState.Event.VideoExportDirectorySelected -> {
                setEffect(SettingsState.Effect.OpenVideoExportDirectoryPicker)
            }

            SettingsState.Event.VideoExportAutoToggled -> viewModelScope.launch {
                val enabled = !currentState.videoExportAutoEnabled
                analytics.eventVideoExportAutoToggled(enabled)
                settingsStore.setVideoExportAutoEnabled(enabled)
            }

            SettingsState.Event.VideoDownloadWifiOnlyToggled -> viewModelScope.launch {
                val enabled = !currentState.videoDownloadWifiOnly
                analytics.eventVideoDownloadWifiOnlyToggled(enabled)
                setVideoDownloadWifiOnly(enabled)
            }

            is SettingsState.Event.VideoExportDirectoryGranted ->
                storageHandler.onVideoExportDirectoryGranted(event.uri)

            SettingsState.Event.CacheStorageRefreshRequested -> storageHandler.loadCacheStorage()
            SettingsState.Event.ClearCacheRequested -> storageHandler.clearCache()

            SettingsState.Event.SaveLastSearchToggled -> viewModelScope.launch {
                val enabled = !currentState.saveLastSearchEnabled
                analytics.eventSaveLastSearchToggled(enabled)
                settingsStore.setSaveLastSearchEnabled(enabled)
            }

            SettingsState.Event.ReleaseHistorySelected ->
                nav.navigate(UpdateDestination(version = "", apkUrl = "", changelog = ""))
            SettingsState.Event.CheckUpdate -> updatesHandler.checkForUpdates()
            SettingsState.Event.BetaUpdatesToggled -> updatesHandler.toggleBetaUpdates()

            SettingsState.Event.AppLogRecordingToggled -> {
                if (currentState.appLogRecordingEnabled) {
                    viewModelScope.launch {
                        analytics.eventAppLogRecordingToggled(false)
                        settingsStore.setAppLogRecordingEnabled(false)
                    }
                } else {
                    // Включение требует холодного старта — сначала предупреждаем.
                    setState { copy(isLogRecordingRestartConfirmVisible = true) }
                }
            }

            SettingsState.Event.AppLogRecordingEnableDismissed ->
                setState { copy(isLogRecordingRestartConfirmVisible = false) }

            SettingsState.Event.AppLogRecordingEnableConfirmed -> viewModelScope.launch {
                setState { copy(isLogRecordingRestartConfirmVisible = false) }
                analytics.eventAppLogRecordingToggled(true)
                // Перезапуск — только после того, как флаг записан в DataStore.
                settingsStore.setAppLogRecordingEnabled(true)
                setEffect(SettingsState.Effect.ColdRestartApplication)
            }

            SettingsState.Event.PlayerDiagnosticsOverlayToggled -> viewModelScope.launch {
                val enabled = !currentState.playerDiagnosticsOverlayEnabled
                analytics.eventPlayerDiagnosticsOverlayToggled(enabled)
                settingsStore.setPlayerDiagnosticsOverlayEnabled(enabled)
            }

            SettingsState.Event.ReleaseNotesRequested -> updatesHandler.loadReleaseNotes()
            SettingsState.Event.MoreReleaseNotesRequested -> updatesHandler.loadReleaseNotes(more = true)
            SettingsState.Event.ShareLogsClicked -> storageHandler.shareLogs()
            SettingsState.Event.SaveLogsClicked -> storageHandler.saveLogs()
        }
    }
}
