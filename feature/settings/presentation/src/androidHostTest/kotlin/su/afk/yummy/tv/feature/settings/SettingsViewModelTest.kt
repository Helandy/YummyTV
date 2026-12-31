package su.afk.yummy.tv.feature.settings

import android.net.Uri
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.SettingsSnapshot
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentIndexerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.model.settings.WatchedThresholds
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.api.YaniSessionSnapshot
import su.afk.yummy.tv.core.preferences.interfacelanguage.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.core.testing.collectEmissions
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.core.utils.logging.AppLogExporter
import su.afk.yummy.tv.core.utils.system.CacheStorageInspector
import su.afk.yummy.tv.core.utils.system.CacheStorageReport
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppSummary
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository
import su.afk.yummy.tv.domain.account.usecase.ApplyYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.CreateYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.GetYaniDevAppsUseCase
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.model.AppReleaseHistoryPage
import su.afk.yummy.tv.domain.update.model.AppReleaseNotes
import su.afk.yummy.tv.domain.update.repository.UpdateRepository
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.settings.SettingsState.Effect
import su.afk.yummy.tv.feature.settings.SettingsState.Event
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.settings.model.TorrServerCheckStatus
import su.afk.yummy.tv.feature.settings.model.UpdateCheckStatus
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class SettingsViewModelTest : BaseUnitTest() {

    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val clientPreferences: ClientPreferencesRepository = mockk(relaxed = true)
    private val settingsStore: SettingsStore = mockk(relaxed = true)
    private val episodePushSettingsStore: EpisodePushSettingsStore = mockk(relaxed = true)
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore = mockk(relaxed = true)
    private val episodePushEnabled = MutableStateFlow(true)
    private val yaniAuthPreferences: YaniAuthPreferences = mockk()
    private val interfaceModePreferences: AppInterfaceModePreferences = mockk(relaxed = true)
    private val interfaceLanguagePreferences: AppInterfaceLanguagePreferences = mockk(relaxed = true)
    private val tvIntegration: ITvIntegration = mockk(relaxed = true)
    private val nav: INavigationManager = mockk(relaxed = true)
    private val accountNavigator: IAccountNavigator = mockk(relaxed = true)
    private val libraryNavigator: ILibraryNavigator = mockk(relaxed = true)
    private val analytics: SettingsAnalytics = mockk(relaxed = true)
    private val exportRepository: VideoDownloadExportRepository = mockk(relaxed = true)
    private val cacheStorageInspector: CacheStorageInspector = mockk()
    private val storageCleanup: StorageCleanup = mockk(relaxed = true)
    private val imageCacheCleaner: ImageCacheCleaner = mockk(relaxed = true)
    private val appLogExporter: AppLogExporter = mockk()
    private val checkUpdate: CheckAppUpdateUseCase = mockk(relaxed = true)
    private val updateRepository: UpdateRepository = mockk()
    private val analyticsDeviceIdProvider: AnalyticsDeviceIdProvider = mockk()

    private val snapshot = MutableStateFlow(snapshot())
    private val saveLastSearch = MutableStateFlow(false)
    private val betaUpdates = MutableStateFlow(false)
    private val playerDiagnosticsOverlay = MutableStateFlow(false)
    private val storageMode = MutableStateFlow(TokenStorageMode.entries.first())
    private val exportDestination = MutableStateFlow<VideoExportDestination?>(null)
    private val downloadRepository: VideoDownloadRepository = mockk(relaxed = true)
    private val torrServerChecker: TorrServerChecker = mockk()
    private val torrentSettings = MutableStateFlow(
        TorrentSettings(
            enabled = true,
            torrServerUrl = "http://192.168.1.5:8090",
            jackettEnabled = true,
            jackettUrl = "http://192.168.1.10:9117",
        ),
    )

    @Before
    fun setUp() {
        every { settingsStore.settingsSnapshot } returns snapshot
        every { episodePushSettingsStore.enabled } returns episodePushEnabled
        every { episodePushSettingsStore.libraryEnabled } returns MutableStateFlow(true)
        every { appLifecycleSettingsStore.notificationPermissionRequested } returns MutableStateFlow(false)
        every { settingsStore.playerSubtitleStyle } returns MutableStateFlow(mockk<PlayerSubtitleStyleSettings>())
        every { settingsStore.mobilePlayerGestureTutorialDismissed } returns MutableStateFlow(false)
        every { settingsStore.tvPlayerControlsTutorialDismissed } returns MutableStateFlow(false)
        every { settingsStore.saveLastSearchEnabled } returns saveLastSearch
        every { settingsStore.betaUpdatesEnabled } returns betaUpdates
        every { settingsStore.appLogRecordingEnabled } returns MutableStateFlow(false)
        every { settingsStore.playerDiagnosticsOverlayEnabled } returns playerDiagnosticsOverlay
        every { yaniAuthPreferences.storageMode } returns storageMode
        every { yaniAuthPreferences.activeSession } returns
            MutableStateFlow(YaniSessionSnapshot(userId = 1, token = "user-token"))
        every { tvIntegration.previewChannelBrowsable } returns MutableStateFlow(true)
        every { exportRepository.observeDestination() } returns exportDestination
        every { interfaceModePreferences.selectedMode } returns AppInterfaceMode.MOBILE
        every { interfaceLanguagePreferences.selectedLanguage } returns AppInterfaceLanguage.SYSTEM
        coEvery { cacheStorageInspector.inspect() } returns
            CacheStorageReport(entries = emptyList(), totalBytes = 1_024L)
        coEvery { analyticsDeviceIdProvider.deviceId() } returns "abcdefgh"
        every { settingsStore.torrentSettings } returns torrentSettings
        coEvery { torrServerChecker.check(any()) } returns TorrServerCheckResult.Ok("MatriX.136")
        coEvery { torrServerChecker.checkIndexer(any(), TorrentIndexer.JACRED) } returns
            TorrentIndexerCheckResult.Unreachable
        coEvery { torrServerChecker.checkIndexer(any(), TorrentIndexer.JACKETT) } returns
            TorrentIndexerCheckResult.Ok
    }

    private fun createViewModel(
        withTorrServerChecker: Boolean = false,
        createYaniDevApp: CreateYaniDevAppUseCase? = null,
        getYaniDevApps: GetYaniDevAppsUseCase? = null,
        applyYaniDevApp: ApplyYaniDevAppUseCase? = null,
        deleteYaniDevApp: DeleteYaniDevAppUseCase? = null,
        hasGuestData: suspend () -> Boolean = { false },
        clearGuestData: suspend () -> Unit = {},
    ) = SettingsViewModel(
        errorHandler = errorHandler,
        retryStorage = retryStorage,
        nav = nav,
        accountNavigator = accountNavigator,
        libraryNavigator = libraryNavigator,
        settingsStore = settingsStore,
        clientPreferences = clientPreferences,
        appClock = object : AppClock {
            override fun nowMillis() = 0L
        },
        episodePushSettingsStore = episodePushSettingsStore,
        appLifecycleSettingsStore = appLifecycleSettingsStore,
        yaniAuthPreferences = yaniAuthPreferences,
        initialMode = interfaceModePreferences.selectedMode ?: AppInterfaceMode.MOBILE,
        selectMode = interfaceModePreferences::select,
        volumeSupported = true,
        initialLanguage = interfaceLanguagePreferences.selectedLanguage,
        selectLanguage = interfaceLanguagePreferences::select,
        channelBrowsable = tvIntegration.previewChannelBrowsable,
        requestChannel = tvIntegration::requestPreviewChannelBrowsable,
        analytics = analytics,
        observeVideoExportDestination = ObserveVideoExportDestinationUseCase(exportRepository),
        selectVideoExportDestination = SelectVideoExportDestinationUseCase(exportRepository),
        setVideoDownloadWifiOnly = SetVideoDownloadWifiOnlyUseCase(downloadRepository),
        inspectStorage = cacheStorageInspector::inspect,
        purgeCaches = storageCleanup::purgeAllCaches,
        clearImages = imageCacheCleaner::clear,
        shareDump = { appLogExporter.shareUri(appLogExporter.buildDump()).toString() },
        saveDump = { appLogExporter.saveToStorage(appLogExporter.buildDump()) },
        checkAppUpdate = checkUpdate,
        versionSupportChecker = mockk { every { isCurrentVersionSupported() } returns true },
        getAppReleaseHistory = GetAppReleaseHistoryUseCase(updateRepository),
        analyticsDeviceIdProvider = analyticsDeviceIdProvider,
        torrServerChecker = torrServerChecker.takeIf { withTorrServerChecker },
        versionName = "1.0.0",
        createYaniDevApp = createYaniDevApp,
        getYaniDevApps = getYaniDevApps,
        applyYaniDevApp = applyYaniDevApp,
        deleteYaniDevApp = deleteYaniDevApp,
        hasGuestData = hasGuestData,
        clearGuestData = clearGuestData,
    )

    private fun snapshot(autoPlay: Boolean = false) = SettingsSnapshot(
        appTheme = AppTheme.entries.first(),
        backgroundStyle = BackgroundStyle.entries.first(),
        posterCardSize = PosterCardSize.entries.first(),
        showCatalogTitleYear = false,
        newEpisodesSectionEnabled = true,
        newEpisodesSources = NewEpisodesSource.DEFAULT,
        showLibraryTitleYear = false,
        libraryContinueWatchingCardSize = LibraryContinueWatchingCardSize.entries.first(),
        preferredVideoQuality = PreferredVideoQuality.entries.first(),
        watchNextEnabled = false,
        autoSkipOpeningsEndings = false,
        autoSkipDelaySeconds = 1,
        showOpeningOnTimeline = false,
        autoPlayNextEpisode = autoPlay,
        nextEpisodeSwitchDelaySeconds = 1,
        playerControlsAutoHideSeconds = 1,
        pictureInPictureEnabled = false,
        playerOrientationMode = PlayerOrientationMode.entries.first(),
        suggestNextEpisodeOnWatched = false,
        watchedThresholds = WatchedThresholds(),
        tvPlayerVolumeKeysEnabled = false,
        advancedPlayerVolumeEnabled = false,
        volumeStabilizationEnabled = false,
        playerBufferProfile = PlayerBufferProfile.entries.first(),
        videoExportAutoEnabled = false,
        yaniApplicationToken = "token",
        contentLanguage = YaniContentLanguage.entries.first(),
    )

    @Test
    fun `manual check distinguishes current failed and available updates`() {
        val vm = createViewModel()
        coEvery { checkUpdate(false, false, true) } returns null
        vm.setEvent(Event.CheckUpdate)
        assertEquals(UpdateCheckStatus.Current, vm.currentState.updateCheck)
        coEvery { checkUpdate(false, false, true) } throws IllegalStateException()
        vm.setEvent(Event.CheckUpdate)
        assertEquals(UpdateCheckStatus.Error, vm.currentState.updateCheck)
        coEvery { checkUpdate(false, false, true) } returns AppRelease("2.0", "notes", "url")
        vm.setEvent(Event.CheckUpdate)
        verify { nav.navigate(UpdateDestination("2.0", "url", "notes", updatesCount = 1)) }
        assertEquals(UpdateCheckStatus.Idle, vm.currentState.updateCheck)
    }

    @Test
    fun `snapshot and the stored values are mirrored into the state`() {
        val state = createViewModel().currentState

        assertEquals("token", state.yaniApplicationToken)
        assertFalse(state.isFallbackSessionStorage.xor(storageMode.value == TokenStorageMode.FALLBACK))
        assertTrue(state.isPreviewChannelBrowsable)
        assertEquals(AppInterfaceMode.MOBILE, state.interfaceMode)
        verify(exactly = 1) { analytics.eventScreenOpened() }
    }

    @Test
    fun `later snapshot updates reach the state`() {
        val vm = createViewModel()

        snapshot.value = snapshot(autoPlay = true)

        assertTrue(vm.currentState.autoPlayNextEpisode)
    }

    @Test
    fun `episode push toggles are persisted and tracked`() {
        val vm = createViewModel()

        vm.setEvent(Event.EpisodePushToggled(false))
        vm.setEvent(Event.LibraryEpisodePushToggled(false))

        coVerify(exactly = 1) { episodePushSettingsStore.setEnabled(false) }
        coVerify(exactly = 1) { episodePushSettingsStore.setLibraryEnabled(false) }
        verify(exactly = 1) { analytics.eventEpisodePushToggled(false) }
        verify(exactly = 1) { analytics.eventLibraryEpisodePushToggled(false) }
        assertTrue(vm.currentState.libraryEpisodePushEnabled)
    }

    @Test
    fun `cache storage and device id are loaded`() {
        val state = createViewModel().currentState

        assertFalse(state.isCacheStorageLoading)
        assertEquals(1_024L, state.cacheStorageTotalBytes)
        assertEquals("abc def gh", state.analyticsDeviceId)
    }

    @Test
    fun `failed cache inspection keeps the previous values and stops loading`() {
        coEvery { cacheStorageInspector.inspect() } throws IllegalStateException("boom")

        val state = createViewModel().currentState

        assertFalse(state.isCacheStorageLoading)
        assertEquals(0L, state.cacheStorageTotalBytes)
    }

    @Test
    fun `refresh request inspects the cache again`() {
        val vm = createViewModel()

        vm.setEvent(Event.CacheStorageRefreshRequested)

        coVerify(exactly = 2) { cacheStorageInspector.inspect() }
    }

    @Test
    fun `clear cache purges database and image caches and reports success`() {
        val vm = createViewModel()

        vm.setEvent(Event.ClearCacheRequested)

        coVerify(exactly = 1) { storageCleanup.purgeAllCaches() }
        coVerify(exactly = 1) { imageCacheCleaner.clear() }
        assertFalse(vm.currentState.isCacheClearing)
    }

    @Test
    fun `clear cache still clears images when the database purge fails`() {
        coEvery { storageCleanup.purgeAllCaches() } throws IllegalStateException("boom")
        val vm = createViewModel()

        vm.setEvent(Event.ClearCacheRequested)

        coVerify(exactly = 1) { imageCacheCleaner.clear() }
        assertFalse(vm.currentState.isCacheClearing)
    }

    @Test
    fun `clear guest data request reports empty when guest storage has no data`() = runTest {
        val vm = createViewModel(hasGuestData = { false })
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ClearGuestDataRequested)

        assertFalse(vm.currentState.isGuestDataClearConfirmVisible)
        assertEquals(listOf<Effect>(Effect.GuestDataAlreadyEmpty), effects)
    }

    @Test
    fun `clear guest data request opens confirmation when guest storage has data`() {
        val vm = createViewModel(hasGuestData = { true })

        vm.setEvent(Event.ClearGuestDataRequested)

        assertTrue(vm.currentState.isGuestDataClearConfirmVisible)
    }

    @Test
    fun `clear guest data confirm deletes guest data and reports success`() = runTest {
        var cleared = 0
        val vm = createViewModel(
            hasGuestData = { true },
            clearGuestData = { cleared++ },
        )
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ClearGuestDataRequested)
        vm.setEvent(Event.ClearGuestDataConfirmed)

        assertEquals(1, cleared)
        assertFalse(vm.currentState.isGuestDataClearConfirmVisible)
        assertFalse(vm.currentState.isGuestDataClearing)
        assertEquals(listOf<Effect>(Effect.GuestDataCleared), effects)
    }

    @Test
    fun `clear guest data confirm reports failure when cleanup throws`() = runTest {
        val vm = createViewModel(
            hasGuestData = { true },
            clearGuestData = { throw IllegalStateException("disk error") },
        )
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ClearGuestDataRequested)
        vm.setEvent(Event.ClearGuestDataConfirmed)

        assertFalse(vm.currentState.isGuestDataClearConfirmVisible)
        assertFalse(vm.currentState.isGuestDataClearing)
        assertEquals(listOf<Effect>(Effect.GuestDataClearFailed), effects)
    }

    @Test
    fun `clear guest data dismiss closes dialog without deleting guest data`() {
        var cleared = 0
        val vm = createViewModel(
            hasGuestData = { true },
            clearGuestData = { cleared++ },
        )

        vm.setEvent(Event.ClearGuestDataRequested)
        vm.setEvent(Event.ClearGuestDataDismissed)

        assertEquals(0, cleared)
        assertFalse(vm.currentState.isGuestDataClearConfirmVisible)
    }

    @Test
    fun `video export directory name follows the destination`() {
        exportDestination.value = VideoExportDestination("content://dir", "Movies")

        val state = createViewModel().currentState

        assertEquals("Movies", state.videoExportDirectoryName)
    }

    @Test
    fun `changing the interface mode saves it and asks for a restart`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.InterfaceModeSelected(AppInterfaceMode.MOBILE))
        assertTrue(effects.isEmpty())

        val other = AppInterfaceMode.entries.first { it != AppInterfaceMode.MOBILE }
        vm.setEvent(Event.InterfaceModeSelected(other))

        verify(exactly = 1) { interfaceModePreferences.select(other) }
        assertEquals(other, vm.currentState.interfaceMode)
        assertEquals(listOf<Effect>(Effect.RestartApplication), effects)
    }

    @Test
    fun `changing the interface language saves it and asks for a cold restart`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.InterfaceLanguageSelected(AppInterfaceLanguage.SYSTEM))
        assertTrue(effects.isEmpty())

        vm.setEvent(Event.InterfaceLanguageSelected(AppInterfaceLanguage.ENGLISH))

        verify(exactly = 1) { interfaceLanguagePreferences.select(AppInterfaceLanguage.ENGLISH) }
        assertEquals(AppInterfaceLanguage.ENGLISH, vm.currentState.interfaceLanguage)
        assertEquals(listOf<Effect>(Effect.ColdRestartApplication), effects)
    }

    @Test
    fun `disable video enhancement on 1080p toggle writes the opposite value to the store`() {
        val vm = createViewModel()

        vm.setEvent(Event.DisableVideoEnhancementOn1080pToggled)

        coVerify(exactly = 1) { settingsStore.setDisableVideoEnhancementOn1080p(false) }
    }

    @Test
    fun `keep video enhancement on frame drops toggle writes the opposite value to the store`() {
        val vm = createViewModel()

        vm.setEvent(Event.KeepVideoEnhancementOnFrameDropsToggled)

        coVerify(exactly = 1) { settingsStore.setKeepVideoEnhancementOnFrameDrops(true) }
    }

    @Test
    fun `minimal details toggle writes the opposite value and reports it`() {
        val vm = createViewModel()

        vm.setEvent(Event.MinimalDetailsToggled)

        coVerify(exactly = 1) { settingsStore.setMinimalDetails(true) }
        verify(exactly = 1) { analytics.eventMinimalDetailsToggled(true) }
    }

    @Test
    fun `toggles write the opposite value to the store`() {
        val vm = createViewModel()

        vm.setEvent(Event.AutoPlayNextEpisodeToggled)
        vm.setEvent(Event.WatchNextToggled)
        vm.setEvent(Event.SaveLastSearchToggled)
        vm.setEvent(Event.BetaUpdatesToggled)

        coVerify(exactly = 1) { settingsStore.setAutoPlayNextEpisode(true) }
        coVerify(exactly = 1) { settingsStore.setWatchNextEnabled(true) }
        coVerify(exactly = 1) { settingsStore.setSaveLastSearchEnabled(true) }
        coVerify(exactly = 1) { settingsStore.setBetaUpdatesEnabled(true) }
        verify(exactly = 1) { analytics.eventAutoPlayNextEpisodeToggled(true) }
    }

    @Test
    fun `selections are saved`() {
        val vm = createViewModel()

        vm.setEvent(Event.AppThemeSelected(AppTheme.entries.last()))
        vm.setEvent(Event.AutoSkipDelayChanged(7))
        vm.setEvent(Event.TitleCardLayoutSelected(TitleCardLayout.ROW))

        coVerify(exactly = 1) { clientPreferences.update(palette = AppTheme.entries.last()) }
        coVerify(exactly = 1) { settingsStore.setAutoSkipDelaySeconds(7) }
        coVerify(exactly = 1) { settingsStore.setTitleCardLayout(TitleCardLayout.ROW) }
    }

    @Test
    fun `mobile navigation style is observed and saved`() {
        val vm = createViewModel()
        assertEquals(MobileNavigationBarStyle.STANDARD, vm.currentState.mobileNavigationBarStyle)

        vm.setEvent(Event.MobileNavigationBarStyleSelected(MobileNavigationBarStyle.FLOATING))
        coVerify(exactly = 1) { settingsStore.setMobileNavigationBarStyle(MobileNavigationBarStyle.FLOATING) }

        snapshot.value = snapshot.value.copy(mobileNavigationBarStyle = MobileNavigationBarStyle.FLOATING)
        assertEquals(MobileNavigationBarStyle.FLOATING, vm.currentState.mobileNavigationBarStyle)
    }

    @Test
    fun `application token is shown immediately and saved`() {
        val vm = createViewModel()

        vm.setEvent(Event.YaniApplicationTokenChanged("new"))

        assertEquals("new", vm.currentState.yaniApplicationToken)
        coVerify(exactly = 1) { settingsStore.setYaniApplicationToken("new") }
    }

    @Test
    fun `passkey auth toggle is off by default and writes opposite value`() {
        val vm = createViewModel()
        assertFalse(vm.currentState.yaniPasskeyAuthVisible)

        vm.setEvent(Event.YaniPasskeyAuthVisibleToggled)

        coVerify(exactly = 1) { settingsStore.setYaniPasskeyAuthVisible(true) }
    }

    @Test
    fun `video export directory picker is requested`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.VideoExportDirectorySelected)

        assertEquals(listOf<Effect>(Effect.OpenVideoExportDirectoryPicker), effects)
    }

    @Test
    fun `failed export directory selection is reported`() = runTest {
        coEvery { exportRepository.selectDestination(any()) } throws IllegalStateException("denied")
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.VideoExportDirectoryGranted("content://dir"))

        assertEquals(listOf<Effect>(Effect.VideoExportDirectorySelectionFailed), effects)
    }

    @Test
    fun `release notes are loaded once and failures can be retried`() {
        coEvery { updateRepository.releaseHistory("1.0.0", false) } throws IllegalStateException("boom")
        val vm = createViewModel()

        vm.setEvent(Event.ReleaseNotesRequested)
        assertEquals(ReleaseNotesStatus.Error, vm.currentState.releaseNotes)

        coEvery { updateRepository.releaseHistory("1.0.0", false) } returns
            AppReleaseHistoryPage(listOf(AppReleaseNotes("1.0.0", "2026-09-20", "notes", false)), true)
        vm.setEvent(Event.ReleaseNotesRequested)
        val loaded = vm.currentState.releaseNotes as ReleaseNotesStatus.Loaded
        assertEquals("20.09.2026", loaded.items.single().date)
        assertTrue(loaded.items.single().isCurrent)

        vm.setEvent(Event.ReleaseNotesRequested)
        coVerify(exactly = 2) { updateRepository.releaseHistory(any(), any(), any()) }

        coEvery { updateRepository.releaseHistory("1.0.0", false, 2) } throws IllegalStateException()
        vm.setEvent(Event.MoreReleaseNotesRequested)
        assertEquals(loaded.copy(loadMoreFailed = true), vm.currentState.releaseNotes)

        val older = AppReleaseNotes("0.9", "2026-09-10", "older", false)
        coEvery { updateRepository.releaseHistory("1.0.0", false, 2) } returns
            AppReleaseHistoryPage(listOf(older), false)
        vm.setEvent(Event.MoreReleaseNotesRequested)
        val complete = vm.currentState.releaseNotes as ReleaseNotesStatus.Loaded
        assertEquals(2, complete.items.size)
        assertEquals(null, complete.nextPage)
        vm.setEvent(Event.MoreReleaseNotesRequested)
        coVerify(exactly = 4) { updateRepository.releaseHistory(any(), any(), any()) }
    }

    @Test
    fun `beta channel toggle invalidates the loaded release notes`() {
        coEvery { updateRepository.releaseHistory(any(), any()) } returns AppReleaseHistoryPage(emptyList(), false)
        val vm = createViewModel()
        vm.setEvent(Event.ReleaseNotesRequested)

        vm.setEvent(Event.BetaUpdatesToggled)

        assertEquals(ReleaseNotesStatus.Idle, vm.currentState.releaseNotes)
    }

    @Test
    fun `shared logs become an effect and failures report a logs error`() = runTest {
        val file = mockk<java.io.File>()
        val uri = mockk<Uri>()
        every { uri.toString() } returns "content://logs"
        coEvery { appLogExporter.buildDump() } returns file
        every { appLogExporter.shareUri(file) } returns uri
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ShareLogsClicked)
        assertEquals(listOf<Effect>(Effect.ShareLogs("content://logs")), effects)

        coEvery { appLogExporter.buildDump() } throws IllegalStateException("boom")
        vm.setEvent(Event.ShareLogsClicked)
        assertEquals(Effect.LogsFailed, effects.last())
    }

    @Test
    fun `navigation events open their destinations`() {
        every { libraryNavigator.getListTransferDest() } returns LibraryListTransferDestination
        val vm = createViewModel()

        vm.setEvent(Event.CategorySelected(SettingsCategory.entries.first()))
        vm.setEvent(Event.LoginOnTvSelected)
        vm.setEvent(Event.ListTransferSelected)
        vm.setEvent(Event.BackSelected)

        verify(exactly = 1) { nav.navigate(SettingsCategoryDestination(SettingsCategory.entries.first())) }
        verify(exactly = 1) { accountNavigator.getLocalAuthDest() }
        verify(exactly = 1) { nav.navigate(LibraryListTransferDestination) }
        verify(exactly = 1) { nav.back() }
    }

    @Test
    fun `connection check reports the server and every active indexer`() {
        val vm = createViewModel(withTorrServerChecker = true)

        vm.setEvent(Event.TorrServerCheckRequested)

        assertEquals(
            TorrServerCheckStatus.Done(
                result = TorrServerCheckResult.Ok("MatriX.136"),
                indexers = mapOf(
                    TorrentIndexer.JACRED to TorrentIndexerCheckResult.Unreachable,
                    TorrentIndexer.JACKETT to TorrentIndexerCheckResult.Ok,
                ),
            ),
            vm.currentState.torrServerCheck,
        )
    }

    @Test
    fun `indexer without an address is not checked`() {
        torrentSettings.value = torrentSettings.value.copy(jackettUrl = "")
        val vm = createViewModel(withTorrServerChecker = true)

        vm.setEvent(Event.TorrServerCheckRequested)

        val status = vm.currentState.torrServerCheck as TorrServerCheckStatus.Done
        assertEquals(setOf(TorrentIndexer.JACRED), status.indexers.keys)
        coVerify(exactly = 0) { torrServerChecker.checkIndexer(any(), TorrentIndexer.JACKETT) }
    }

    @Test
    fun `connection check is unavailable without a checker`() {
        val vm = createViewModel()

        vm.setEvent(Event.TorrServerCheckRequested)

        assertFalse(vm.currentState.torrServerCheckAvailable)
        assertEquals(TorrServerCheckStatus.Idle, vm.currentState.torrServerCheck)
    }

    @Test
    fun `editing an indexer resets the previous check result`() {
        val vm = createViewModel(withTorrServerChecker = true)
        vm.setEvent(Event.TorrServerCheckRequested)

        vm.setEvent(Event.TorrentSettingsChanged(vm.currentState.torrent.copy(jackettApiKey = "new-key")))

        assertEquals(TorrServerCheckStatus.Idle, vm.currentState.torrServerCheck)
    }

    @Test
    fun `changing the sort keeps the previous check result`() {
        val vm = createViewModel(withTorrServerChecker = true)
        vm.setEvent(Event.TorrServerCheckRequested)

        vm.setEvent(Event.TorrentSettingsChanged(vm.currentState.torrent.copy(sortReversed = true)))

        assertTrue(vm.currentState.torrServerCheck is TorrServerCheckStatus.Done)
    }

    @Test
    fun `toggling player diagnostics overlay persists new value and tracks analytics`() {
        val vm = createViewModel()

        vm.setEvent(Event.PlayerDiagnosticsOverlayToggled)

        coVerify(exactly = 1) { settingsStore.setPlayerDiagnosticsOverlayEnabled(true) }
        verify(exactly = 1) { analytics.eventPlayerDiagnosticsOverlayToggled(true) }
    }

    @Test
    fun `toggling enabled player diagnostics overlay turns it off`() {
        playerDiagnosticsOverlay.value = true
        val vm = createViewModel()

        vm.setEvent(Event.PlayerDiagnosticsOverlayToggled)

        coVerify(exactly = 1) { settingsStore.setPlayerDiagnosticsOverlayEnabled(false) }
        verify(exactly = 1) { analytics.eventPlayerDiagnosticsOverlayToggled(false) }
    }

    @Test
    fun `auto creating application token updates state with received public token`() = runTest {
        val repo = mockk<DeveloperAppsRepository>()
        coEvery { repo.createApp(any(), any()) } returns 77
        coEvery { repo.getAppById(77) } returns YaniDevAppDetails(77, "YummyTV", "", "auto_tok_77")
        coEvery { repo.saveApplicationToken("auto_tok_77") } returns Unit
        coEvery { repo.refreshQuota() } returns Unit
        val vm = createViewModel(createYaniDevApp = CreateYaniDevAppUseCase(repo))

        vm.setEvent(Event.YaniApplicationTokenAutoCreateSelected)

        assertEquals("auto_tok_77", vm.currentState.yaniApplicationToken)
        assertFalse(vm.currentState.isCreatingYaniAppToken)
        assertEquals(null, vm.currentState.yaniAppTokenCreationError)
        coVerify(exactly = 1) { repo.refreshQuota() }
    }

    @Test
    fun `expanding dev apps loads list and supports apply and delete`() = runTest {
        val repo = mockk<DeveloperAppsRepository>()
        val app1 = YaniDevAppSummary(appId = 10, name = "YummyTV", description = "Main")
        val app2 = YaniDevAppSummary(appId = 20, name = "OldApp", description = "Old")
        coEvery { repo.getApps(any(), any(), any()) } returns listOf(app1, app2)
        coEvery { repo.getAppById(10) } returns YaniDevAppDetails(10, "YummyTV", "Main", "tok_10")
        coEvery { repo.saveApplicationToken("tok_10") } returns Unit
        coEvery { repo.refreshQuota() } returns Unit
        coEvery { repo.deleteApp(20) } returns true

        val vm = createViewModel(
            getYaniDevApps = GetYaniDevAppsUseCase(repo),
            applyYaniDevApp = ApplyYaniDevAppUseCase(repo),
            deleteYaniDevApp = DeleteYaniDevAppUseCase(repo),
        )

        vm.setEvent(Event.YaniDevAppsToggled)
        assertTrue(vm.currentState.yaniDevApps.expanded)
        assertEquals(listOf(app1, app2), vm.currentState.yaniDevApps.apps)

        vm.setEvent(Event.YaniDevAppApplySelected(10))
        assertEquals("tok_10", vm.currentState.yaniApplicationToken)

        vm.setEvent(Event.YaniDevAppDeleteSelected(20))
        assertEquals(listOf(app1), vm.currentState.yaniDevApps.apps)
    }
}
