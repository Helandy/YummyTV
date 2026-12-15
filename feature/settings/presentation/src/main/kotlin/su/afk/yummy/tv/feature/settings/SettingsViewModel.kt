package su.afk.yummy.tv.feature.settings

import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Optional
import javax.inject.Inject
import javax.inject.Named
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.DetailsSectionConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.core.utils.logging.AppLogExporter
import su.afk.yummy.tv.core.utils.system.CacheStorageInspector
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.settings.mapper.toReleaseNoteItem
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.settings.model.TorrServerCheckStatus
import su.afk.yummy.tv.feature.settings.model.UpdateCheckStatus
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.settings.utils.groupedByThree
import su.afk.yummy.tv.feature.settings.utils.movedDetailsSection
import su.afk.yummy.tv.feature.settings.utils.movedHomeBlock
import su.afk.yummy.tv.feature.settings.utils.movedLibraryTab
import su.afk.yummy.tv.feature.settings.utils.toggledDetailsSection
import su.afk.yummy.tv.feature.settings.utils.toggledHomeBlock
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

@HiltViewModel
class SettingsViewModel @Inject internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val settingsStore: SettingsStore,
    private val appClock: AppClock,
    private val episodePushSettingsStore: EpisodePushSettingsStore,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val interfaceModePreferences: AppInterfaceModePreferences,
    private val interfaceLanguagePreferences: AppInterfaceLanguagePreferences,
    private val tvIntegration: ITvIntegration,
    private val nav: INavigationManager,
    private val accountNavigator: IAccountNavigator,
    private val libraryNavigator: ILibraryNavigator,
    private val analytics: SettingsAnalytics,
    private val observeVideoExportDestination: ObserveVideoExportDestinationUseCase,
    private val selectVideoExportDestination: SelectVideoExportDestinationUseCase,
    private val setVideoDownloadWifiOnly: SetVideoDownloadWifiOnlyUseCase,
    private val cacheStorageInspector: CacheStorageInspector,
    private val storageCleanup: StorageCleanup,
    private val imageCacheCleaner: ImageCacheCleaner,
    private val appLogExporter: AppLogExporter,
    private val checkAppUpdate: CheckAppUpdateUseCase,
    private val versionSupportChecker: VersionSupportChecker,
    private val getAppReleaseHistory: GetAppReleaseHistoryUseCase,
    private val analyticsDeviceIdProvider: AnalyticsDeviceIdProvider,
    private val torrServerChecker: Optional<TorrServerChecker>,
    @param:Named("appVersionName") private val versionName: String,
) : BaseViewModel<SettingsState.State, SettingsState.Event, SettingsState.Effect>() {

    override fun createInitialState() = SettingsState.State(
        interfaceMode = interfaceModePreferences.selectedMode ?: AppInterfaceMode.MOBILE,
        interfaceLanguage = interfaceLanguagePreferences.selectedLanguage,
        torrServerCheckAvailable = torrServerChecker.isPresent,
    )

    init {
        analytics.eventScreenOpened()
        settingsStore.settingsSnapshot
            .onEach { snapshot ->
                setState {
                    copy(
                        appTheme = snapshot.appTheme,
                        backgroundStyle = snapshot.backgroundStyle,
                        navTransitionStyle = snapshot.navTransitionStyle,
                        mobileNavigationBarStyle = snapshot.mobileNavigationBarStyle,
                        posterCardSize = snapshot.posterCardSize,
                        titleCardLayout = snapshot.titleCardLayout,
                        showCatalogTitleYear = snapshot.showCatalogTitleYear,
                        showEpisodeFlags = snapshot.showEpisodeFlags,
                        minimalDetails = snapshot.minimalDetails,
                        newEpisodesSectionEnabled = snapshot.homeBlocks.any {
                            it.kind == HomeBlockKind.MY_NEW_EPISODES && it.enabled
                        },
                        homeBlocks = snapshot.homeBlocks.toImmutableList(),
                        detailsSections = snapshot.detailsSections.toImmutableList(),
                        seasonalThemeOverride = snapshot.seasonalThemeOverride,
                        seasonalDecorationsEnabled = snapshot.seasonalDecorationsEnabled,
                        seasonalTheme = snapshot.seasonalThemeOverride ?: seasonalThemeAt(appClock.nowMillis()),
                        newEpisodesSources = snapshot.newEpisodesSources,
                        showLibraryTitleYear = snapshot.showLibraryTitleYear,
                        libraryContinueWatchingCardSize = snapshot.libraryContinueWatchingCardSize,
                        preferredVideoQuality = snapshot.preferredVideoQuality,
                        adaptiveVideoQualityEnabled = snapshot.adaptiveVideoQualityEnabled,
                        tvViewerPickerOnStart = snapshot.tvViewerPickerOnStart,
                        watchNextEnabled = snapshot.watchNextEnabled,
                        autoSkipOpeningsEndings = snapshot.autoSkipOpeningsEndings,
                        autoSkipDelaySeconds = snapshot.autoSkipDelaySeconds,
                        movyEnabled = snapshot.movyEnabled,
                        showOpeningOnTimeline = snapshot.showOpeningOnTimeline,
                        autoPlayNextEpisode = snapshot.autoPlayNextEpisode,
                        nextEpisodeSwitchDelaySeconds = snapshot.nextEpisodeSwitchDelaySeconds,
                        playerControlsAutoHideSeconds = snapshot.playerControlsAutoHideSeconds,
                        pictureInPictureEnabled = snapshot.pictureInPictureEnabled,
                        holdToConfirmEnabled = snapshot.holdToConfirmEnabled,
                        playerOrientationMode = snapshot.playerOrientationMode,
                        suggestNextEpisodeOnWatched = snapshot.suggestNextEpisodeOnWatched,
                        autoManageLibraryLists = snapshot.autoManageLibraryLists,
                        watchedThresholds = snapshot.watchedThresholds,
                        tvPlayerVolumeKeysEnabled = snapshot.tvPlayerVolumeKeysEnabled,
                        advancedPlayerVolumeEnabled = snapshot.advancedPlayerVolumeEnabled,
                        volumeStabilizationEnabled = snapshot.volumeStabilizationEnabled,
                        videoEnhancementMode = snapshot.videoEnhancementMode,
                        keepVideoEnhancementOnFrameDrops = snapshot.keepVideoEnhancementOnFrameDrops,
                        audioFocusDisabled = snapshot.audioFocusDisabled,
                        playerBufferProfile = snapshot.playerBufferProfile,
                        browserUserAgentProfile = snapshot.browserUserAgentProfile,
                        videoExportAutoEnabled = snapshot.videoExportAutoEnabled,
                        videoDownloadWifiOnly = snapshot.videoDownloadWifiOnly,
                        yaniApplicationToken = snapshot.yaniApplicationToken,
                        contentLanguage = snapshot.contentLanguage,
                        libraryTabOrder = snapshot.libraryTabOrder.toImmutableList(),
                    )
                }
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
        tvIntegration.previewChannelBrowsable
            .onEach { setState { copy(isPreviewChannelBrowsable = it) } }
            .launchIn(viewModelScope)
        observeVideoExportDestination()
            .onEach { destination ->
                setState { copy(videoExportDirectoryName = destination?.displayName) }
            }
            .launchIn(viewModelScope)
        loadCacheStorage()
        loadAnalyticsDeviceId()
    }

    private fun loadAnalyticsDeviceId() {
        viewModelScope.launch {
            val deviceId = runSuspendCatching { analyticsDeviceIdProvider.deviceId() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: return@launch
            setState { copy(analyticsDeviceId = deviceId.groupedByThree()) }
        }
    }

    private fun loadCacheStorage() {
        setState { copy(isCacheStorageLoading = true) }
        viewModelScope.launch {
            val report = runSuspendCatching { cacheStorageInspector.inspect() }.getOrNull()
            setState {
                copy(
                    isCacheStorageLoading = false,
                    cacheStorageEntries = report?.entries?.toImmutableList() ?: cacheStorageEntries,
                    cacheStorageTotalBytes = report?.totalBytes ?: cacheStorageTotalBytes,
                )
            }
        }
    }

    private fun clearCache() {
        if (currentState.isCacheClearing) return
        setState { copy(isCacheClearing = true) }
        viewModelScope.launch {
            val results = listOf(
                runSuspendCatching { storageCleanup.purgeAllCaches() },
                runSuspendCatching { imageCacheCleaner.clear() },
            )
            setState { copy(isCacheClearing = false) }
            setEffect(
                if (results.all { it.isSuccess }) SettingsState.Effect.CacheCleared else SettingsState.Effect.CacheClearFailed,
            )
            loadCacheStorage()
        }
    }

    override fun onEvent(event: SettingsState.Event) {
        when (event) {
            SettingsState.Event.BackSelected -> nav.back()
            is SettingsState.Event.InterfaceModeSelected -> {
                if (event.mode == currentState.interfaceMode) return
                interfaceModePreferences.select(event.mode)
                analytics.eventInterfaceModeSelected(event.mode)
                setState { copy(interfaceMode = event.mode) }
                setEffect(SettingsState.Effect.RestartApplication)
            }

            is SettingsState.Event.AppThemeSelected -> viewModelScope.launch {
                analytics.eventAppThemeSelected(event.theme)
                settingsStore.setAppTheme(event.theme)
            }

            is SettingsState.Event.BackgroundStyleSelected -> viewModelScope.launch {
                analytics.eventBackgroundStyleSelected(event.style)
                settingsStore.setBackgroundStyle(event.style)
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
                tvIntegration.requestPreviewChannelBrowsable()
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

            SettingsState.Event.MovyToggled -> viewModelScope.launch {
                settingsStore.setMovyEnabled(!currentState.movyEnabled)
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

            is SettingsState.Event.TorrentSettingsChanged -> {
                val previous = currentState.torrent
                if (previous.enabled != event.settings.enabled) {
                    analytics.eventTorrentToggled(event.settings.enabled)
                }
                // Старый итог относился к прежним серверу и индексаторам: сбрасываем его при правке адресов, ключа или учётных данных.
                val serverChanged = previous.torrServerUrl != event.settings.torrServerUrl ||
                    previous.torrServerUser != event.settings.torrServerUser ||
                    previous.torrServerPassword != event.settings.torrServerPassword ||
                    previous.jacRedEnabled != event.settings.jacRedEnabled ||
                    previous.jacRedUrl != event.settings.jacRedUrl ||
                    previous.jackettEnabled != event.settings.jackettEnabled ||
                    previous.jackettUrl != event.settings.jackettUrl ||
                    previous.jackettApiKey != event.settings.jackettApiKey
                setState {
                    copy(
                        torrent = event.settings,
                        torrServerCheck = if (serverChanged) TorrServerCheckStatus.Idle else torrServerCheck,
                    )
                }
                viewModelScope.launch {
                    settingsStore.setTorrentSettings(event.settings)
                }
            }

            SettingsState.Event.TorrServerCheckRequested -> {
                val checker = torrServerChecker.orElse(null) ?: return
                if (currentState.torrServerCheck == TorrServerCheckStatus.Checking) return
                setState { copy(torrServerCheck = TorrServerCheckStatus.Checking) }
                val settings = currentState.torrent
                viewModelScope.launch {
                    // Сервер и индексаторы независимы: опрашиваем параллельно, а итог показываем одним разом.
                    val (result, indexers) = coroutineScope {
                        val server = async { checker.check(settings) }
                        val indexers = settings.activeIndexers.map { indexer ->
                            async { indexer to checker.checkIndexer(settings, indexer) }
                        }
                        server.await() to indexers.awaitAll().toMap()
                    }
                    setState { copy(torrServerCheck = TorrServerCheckStatus.Done(result, indexers)) }
                }
            }

            is SettingsState.Event.YaniApplicationTokenChanged -> {
                setState { copy(yaniApplicationToken = event.token) }
                viewModelScope.launch {
                    settingsStore.setYaniApplicationToken(event.token)
                }
            }

            SettingsState.Event.YaniPasskeyAuthVisibleToggled -> viewModelScope.launch {
                settingsStore.setYaniPasskeyAuthVisible(!currentState.yaniPasskeyAuthVisible)
            }

            is SettingsState.Event.InterfaceLanguageSelected -> {
                if (event.language == currentState.interfaceLanguage) return
                interfaceLanguagePreferences.select(event.language)
                analytics.eventInterfaceLanguageSelected(event.language)
                setState { copy(interfaceLanguage = event.language) }
                // Локаль применяется в attachBaseContext, поэтому нужен новый процесс.
                setEffect(SettingsState.Effect.ColdRestartApplication)
            }

            is SettingsState.Event.ContentLanguageSelected -> viewModelScope.launch {
                analytics.eventContentLanguageSelected(event.language)
                settingsStore.setYaniContentLanguage(event.language)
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

            is SettingsState.Event.VideoExportDirectoryGranted -> viewModelScope.launch {
                runSuspendCatching { selectVideoExportDestination(event.uri) }
                    .onFailure {
                        setEffect(SettingsState.Effect.VideoExportDirectorySelectionFailed)
                    }
            }

            SettingsState.Event.CacheStorageRefreshRequested -> loadCacheStorage()
            SettingsState.Event.ClearCacheRequested -> clearCache()

            SettingsState.Event.SaveLastSearchToggled -> viewModelScope.launch {
                val enabled = !currentState.saveLastSearchEnabled
                analytics.eventSaveLastSearchToggled(enabled)
                settingsStore.setSaveLastSearchEnabled(enabled)
            }

            SettingsState.Event.CheckUpdate -> checkForUpdates()

            SettingsState.Event.BetaUpdatesToggled -> viewModelScope.launch {
                val enabled = !currentState.betaUpdatesEnabled
                analytics.eventBetaUpdatesToggled(enabled)
                updateCheckJob?.cancel()
                setState { copy(updateCheck = UpdateCheckStatus.Idle) }
                settingsStore.setBetaUpdatesEnabled(enabled)
                runSuspendCatching { checkAppUpdate.resetChannel() }.getOrNull()
                // История зависит от бета-канала — при следующем открытии загрузим заново.
                releaseNotesJob?.cancel()
                setState { copy(releaseNotes = ReleaseNotesStatus.Idle) }
            }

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

            SettingsState.Event.ReleaseNotesRequested -> loadReleaseNotes()
            SettingsState.Event.MoreReleaseNotesRequested -> loadReleaseNotes(more = true)

            SettingsState.Event.ShareLogsClicked -> viewModelScope.launch {
                runSuspendCatching { appLogExporter.shareUri(appLogExporter.buildDump()).toString() }
                    .onSuccess { setEffect(SettingsState.Effect.ShareLogs(it)) }
                    .onFailure { setEffect(SettingsState.Effect.LogsFailed) }
            }

            SettingsState.Event.SaveLogsClicked -> viewModelScope.launch {
                runSuspendCatching { appLogExporter.saveToStorage(appLogExporter.buildDump()) }
                    .onSuccess { setEffect(SettingsState.Effect.LogsSaved(it)) }
                    .onFailure { setEffect(SettingsState.Effect.LogsFailed) }
            }
        }
    }

    private var updateCheckJob: Job? = null

    // Ручная проверка сразу открывает диалог, включая прогресс уже запущенной загрузки.
    private fun checkForUpdates() {
        if (updateCheckJob?.isActive == true) return
        setState { copy(updateCheck = UpdateCheckStatus.Checking) }
        updateCheckJob = viewModelScope.launch {
            val required = !versionSupportChecker.isCurrentVersionSupported()
            val result = runSuspendCatching {
                checkAppUpdate(settingsStore.betaUpdatesEnabled.first(), required, manual = true)
            }
            val release = result.getOrNull()
            val status = when {
                result.isFailure -> UpdateCheckStatus.Error
                release == null -> UpdateCheckStatus.Current
                else -> UpdateCheckStatus.Idle
            }
            setState { copy(updateCheck = status) }
            if (release != null) {
                val destination = UpdateDestination(
                    version = release.version,
                    apkUrl = release.apkUrl,
                    changelog = release.changelog,
                    required = required,
                    updatesCount = release.updatesCount,
                    isPrerelease = release.isPrerelease,
                )
                if (required) nav.replace(destination) else nav.navigate(destination)
            }
        }
    }

    private var releaseNotesJob: Job? = null

    // При повторном открытии сохраняем список, следующую страницу запрашиваем только по кнопке.
    private fun loadReleaseNotes(more: Boolean = false) {
        val status = currentState.releaseNotes
        val loaded = status as? ReleaseNotesStatus.Loaded
        if (status == ReleaseNotesStatus.Loading || loaded?.loadingMore == true) return
        if (!more && loaded != null) return
        val page = if (more) loaded?.nextPage ?: return else 1
        setState {
            copy(releaseNotes = loaded?.copy(loadingMore = true, loadMoreFailed = false) ?: ReleaseNotesStatus.Loading)
        }
        releaseNotesJob = viewModelScope.launch {
            val result = runSuspendCatching {
                getAppReleaseHistory(versionName, settingsStore.betaUpdatesEnabled.first(), page)
            }.fold(
                onSuccess = { history ->
                    val items = loaded?.items.orEmpty() + history.items.map { it.toReleaseNoteItem(versionName) }
                    ReleaseNotesStatus.Loaded(
                        items = items.distinctBy { it.version to it.isPrerelease }.toImmutableList(),
                        nextPage = if (history.hasNext) page + 1 else null,
                    )
                },
                onFailure = {
                    loaded?.copy(loadingMore = false, loadMoreFailed = true) ?: ReleaseNotesStatus.Error
                },
            )
            setState { copy(releaseNotes = result) }
        }
    }
}
