package su.afk.yummy.tv.feature.home

import androidx.navigation3.runtime.NavKey
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.model.settings.BoostyPromptSnapshot
import su.afk.yummy.tv.core.model.settings.CommunityPromptSnapshot
import su.afk.yummy.tv.core.model.settings.HomeBlockConfig
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.SupportPromptSnapshot
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.core.testing.collectEmissions
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.domain.anime.usecase.SetAnimeRecommendationIgnoredUseCase
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeed
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.domain.home.model.HomeFeedSection
import su.afk.yummy.tv.domain.home.model.HomeFeedSectionType
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.GetHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.GetRecentlyAiredScheduleUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveHomeContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveLibraryNewEpisodeAnimeIdsUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveWatchedEpisodesUseCase
import su.afk.yummy.tv.domain.home.usecase.RefreshHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.RefreshRemoteContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.RemoveCachedContinueWatchingUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkInputDestination
import su.afk.yummy.tv.feature.home.HomeState.Effect
import su.afk.yummy.tv.feature.home.HomeState.Event
import su.afk.yummy.tv.feature.home.di.HomePreviewChannelBridge
import su.afk.yummy.tv.feature.home.handler.HomeAnnouncementHandler
import su.afk.yummy.tv.feature.home.handler.HomeContinueWatchingHandler
import su.afk.yummy.tv.feature.home.handler.HomePromptsHandler
import su.afk.yummy.tv.feature.home.handler.HomeRecommendationHandler
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_next_episode_unavailable_toast
import su.afk.yummy.tv.feature.home.resources.home_refresh_error
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator

class HomeViewModelTest : BaseUnitTest() {

    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val nav: INavigationManager = mockk(relaxed = true)
    private val detailsNavigator: IDetailsNavigator = mockk()
    private val collectionNavigator: ICollectionNavigator = mockk()
    private val reviewsNavigator: IReviewsNavigator = mockk()
    private val scheduleNavigator: IScheduleNavigator = mockk()
    private val catalogSearchOpener: ICatalogSearchOpener = mockk(relaxed = true)
    private val getHomeFeed: GetHomeFeedUseCase = mockk()
    private val getCachedHomeFeed: GetCachedHomeFeedUseCase = mockk()
    private val refreshHomeFeed: RefreshHomeFeedUseCase = mockk()
    private val setAnimeRecommendationIgnored: SetAnimeRecommendationIgnoredUseCase = mockk()
    private val observeContinueWatching: ObserveHomeContinueWatchingUseCase = mockk()
    private val refreshRemoteContinueWatching: RefreshRemoteContinueWatchingUseCase = mockk(relaxed = true)
    private val removeCachedContinueWatching: RemoveCachedContinueWatchingUseCase = mockk(relaxed = true)
    private val observeLibraryNewEpisodeAnimeIds: ObserveLibraryNewEpisodeAnimeIdsUseCase = mockk()
    private val getRecentlyAiredSchedule: GetRecentlyAiredScheduleUseCase = mockk()
    private val observeWatchedEpisodes: ObserveWatchedEpisodesUseCase = mockk()
    private val resolveContinueWatchingLaunch: ResolveContinueWatchingLaunchUseCase = mockk()
    private val playerNavigator: IPlayerNavigator = mockk()
    private val settingsStore: SettingsStore = mockk(relaxed = true)
    private val tvIntegration: ITvIntegration = mockk(relaxed = true) {
        every { isSupported } returns false
    }
    private val featureToggleProvider: FeatureToggleProvider = mockk()
    private val featureToggleUpdateObserver: FeatureToggleUpdateObserver = mockk()
    private val analytics: HomeAnalytics = mockk(relaxed = true)
    private val analyticsTracker: AnalyticsTracker = mockk(relaxed = true)

    private val continueWatching = MutableStateFlow<List<HomeContinueWatchingItem>>(emptyList())
    private val hiddenIds = MutableStateFlow<Set<Int>>(emptySet())
    private val userId = MutableStateFlow(USER_ID)
    private val supportPrompt = MutableStateFlow(SupportPromptSnapshot(dismissed = true, firstEligibleTimeMs = 0L))
    private val communityPrompt = MutableStateFlow(CommunityPromptSnapshot(dismissed = true, firstUseTimeMs = 0L))
    private val boostyPrompt = MutableStateFlow(BoostyPromptSnapshot(dismissed = true, installTimeMs = 0L))
    private val isOffline = MutableStateFlow(false)
    private val connectivityMonitor: NetworkConnectivityMonitor = mockk(relaxed = true) {
        every { isOffline } returns this@HomeViewModelTest.isOffline
    }
    private val navKey: NavKey = mockk()

    private val appClock: AppClock = mockk()

    @Before
    fun setUp() {
        every { appClock.nowMillis() } returns 1_700_000_000_000L
        every { observeContinueWatching() } returns continueWatching
        every { settingsStore.homeBlocks } returns flowOf(HomeBlockConfig.default)
        every { settingsStore.newEpisodesSources } returns flowOf(NewEpisodesSource.DEFAULT)
        every { observeLibraryNewEpisodeAnimeIds(any()) } returns flowOf(emptySet())
        every { observeWatchedEpisodes() } returns flowOf(emptyMap())
        every { settingsStore.hiddenRecommendationIds } returns hiddenIds
        every { settingsStore.yaniUserId } returns userId
        every { settingsStore.yaniContentLanguage } returns emptyFlow()
        every { settingsStore.supportPromptSnapshot } returns supportPrompt
        every { settingsStore.communityPromptSnapshot } returns communityPrompt
        every { settingsStore.boostyPromptSnapshot } returns boostyPrompt
        every { settingsStore.lastSeenAnnouncementId } returns flowOf("")
        every { featureToggleUpdateObserver.currentActivationId } returns 1L
        every { featureToggleUpdateObserver.updates } returns flowOf()
        every { featureToggleProvider.getString(any()) } returns ""
        every { detailsNavigator.getDetailsDest(any()) } returns navKey
        every { collectionNavigator.getCollectionDest(any()) } returns navKey
        every { collectionNavigator.getCollectionsCatalogDest() } returns navKey
        every { reviewsNavigator.feed() } returns navKey
        every { scheduleNavigator.getScheduleDest() } returns navKey
        coEvery { getCachedHomeFeed() } returns null
        coEvery { getHomeFeed() } returns feed()
        coEvery { refreshHomeFeed() } returns feed()
        coEvery { setAnimeRecommendationIgnored(any(), any()) } returns true
        coEvery { getRecentlyAiredSchedule(any()) } returns emptyList()
    }

    private fun createViewModel() = HomeViewModel(
        errorHandler = errorHandler,
        retryStorage = retryStorage,
        openPosts = { nav.navigate(PostsDestination) },
        openBloggers = { nav.navigate(BloggerVideosDestination()) },
        openSiteLink = { nav.navigate(DetailsSiteLinkInputDestination) },
        searchSimilar = { nav.replaceRoot(RootTab.CATALOG, CatalogDestination(initialQuery = it)) },
        navigateRecommendations = { nav.navigate(HomeRecommendationsDestination) },
        navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
        navigateCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
        navigateCollections = { nav.navigate(collectionNavigator.getCollectionsCatalogDest()) },
        navigateReviews = { nav.navigate(reviewsNavigator.feed()) },
        navigateSchedule = { nav.navigate(scheduleNavigator.getScheduleDest()) },
        navigateSearch = { catalogSearchOpener.openSearch() },
        getHomeFeed = getHomeFeed,
        getCachedHomeFeed = getCachedHomeFeed,
        refreshHomeFeed = refreshHomeFeed,
        refreshRemoteContinueWatching = refreshRemoteContinueWatching,
        observeLibraryNewEpisodeAnimeIds = observeLibraryNewEpisodeAnimeIds,
        getRecentlyAiredSchedule = getRecentlyAiredSchedule,
        appClock = appClock,
        observeWatchedEpisodes = observeWatchedEpisodes,
        textContinueWatchingRemoved = { UiText.Plain("removed") },
        textNextEpisodeUnavailableToast = { UiText.Plain("res${Res.string.home_next_episode_unavailable_toast}:$it") },
        textRecommendationAuthRequired = { UiText.Plain("authorization required") },
        textRecommendationError = { UiText.Plain("failed") },
        textRecommendationHidden = { UiText.Plain("hidden") },
        textRefreshError = { UiText.Plain("res${Res.string.home_refresh_error}") },
        progressText = { UiText.Plain(it.toString()) },
        loadError = UiText.Plain("load error"),
        navigatePlayer = { nav.navigate(playerNavigator.getPlayerDest(it)) },
        settingsStore = settingsStore,
        appearance = settingsStore,
        lifecycle = settingsStore,
        previewChannel = object : HomePreviewChannelBridge {
            override val isSupported: Boolean get() = tvIntegration.isSupported
            override val previewChannelBrowsable get() = tvIntegration.previewChannelBrowsable
            override fun requestPreviewChannelBrowsable() = tvIntegration.requestPreviewChannelBrowsable()
        },
        analytics = analytics,
        continueWatchingHandler = HomeContinueWatchingHandler(
            observeContinueWatching = observeContinueWatching,
            removeCachedContinueWatching = removeCachedContinueWatching,
            resolveContinueWatchingLaunch = resolveContinueWatchingLaunch::invoke,
            settingsStore = settingsStore,
        ),
        recommendationHandler = HomeRecommendationHandler(
            settingsStore = settingsStore,
            setAnimeRecommendationIgnored = setAnimeRecommendationIgnored,
        ),
        promptsHandler = HomePromptsHandler(settingsStore = settingsStore),
        announcementHandler = HomeAnnouncementHandler(
            settingsStore = settingsStore,
            featureToggleProvider = featureToggleProvider,
            featureToggleUpdateObserver = featureToggleUpdateObserver,
            analyticsTracker = analyticsTracker,
            appVersionName = "1.31.0",
        ),
        connectivityMonitor = connectivityMonitor,
    )

    private fun item(id: Int) = HomeFeedItem(id, "Title $id", "", null, null, null, mockk())

    private fun feed(recommendations: List<Int> = listOf(1, 2)) = HomeFeed(
        heroItems = emptyList(),
        sections = listOf(
            HomeFeedSection(
                HomeFeedSectionType.RECOMMENDATIONS,
                "For you",
                recommendations.map { id -> item(id).copy(action = HomeFeedItemAction.OpenSeries(id)) },
            ),
        ),
    )

    private fun watching(videoId: Int = 0, episode: String = "", url: String = "") = HomeContinueWatchingItem(
        animeId = 5,
        animeTitle = "Anime",
        description = "",
        poster = null,
        videoId = videoId,
        episode = episode,
        episodeUrl = url,
        positionMs = 0L,
        durationMs = 0L,
        updatedAt = 0L,
        playerName = "",
        dubbing = "",
        screenshotUrl = "",
    )

    private fun HomeFeed.recommendationIds() =
        sections.single { it.type == HomeFeedSectionType.RECOMMENDATIONS }.items.map { it.id }

    @Test
    fun `loads the feed`() {
        val state = createViewModel().currentState

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf(HomeFeedSectionType.RECOMMENDATIONS), state.feed?.sections?.map { it.type })
        verify(exactly = 1) { analytics.eventScreenOpened() }
    }

    @Test
    fun `cached feed is shown first and then replaced by the fresh one`() {
        coEvery { getCachedHomeFeed() } returns feed(recommendations = listOf(9))
        coEvery { getHomeFeed() } returns feed(recommendations = listOf(1, 2))

        val state = createViewModel().currentState

        assertEquals(listOf(1, 2), state.feed?.recommendationIds())
    }

    @Test
    fun `failed load without a feed shows the error and retry recovers`() {
        coEvery { getHomeFeed() } throws IllegalStateException("boom")
        val vm = createViewModel()
        assertEquals("boom", (vm.currentState.error as UiText.Failure).cause.message)
        assertFalse(vm.currentState.isLoading)
        coEvery { getHomeFeed() } returns feed()

        vm.setEvent(Event.RetrySelected)

        assertNull(vm.currentState.error)
        assertNotNull(vm.currentState.feed)
    }

    @Test
    fun `failed refresh keeps the shown feed`() {
        val vm = createViewModel()
        coEvery { refreshHomeFeed() } throws IllegalStateException("boom")

        vm.setEvent(Event.RefreshRequested)

        assertNotNull(vm.currentState.feed)
        assertNull(vm.currentState.error)
    }

    @Test
    fun `failed refresh stops the indicator and shows a toast`() = runTest {
        val vm = createViewModel()
        coEvery { refreshHomeFeed() } throws IllegalStateException("boom")
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.RefreshRequested)

        assertFalse(vm.currentState.isRefreshing)
        assertEquals(Effect.ShowToast(UiText.Plain("res${Res.string.home_refresh_error}")), effects.single())
    }

    @Test
    fun `refresh replaces the feed`() {
        val vm = createViewModel()
        coEvery { refreshHomeFeed() } returns feed(recommendations = listOf(7))

        vm.setEvent(Event.RefreshRequested)

        assertEquals(listOf(7), vm.currentState.feed?.recommendationIds())
    }

    @Test
    fun `removing continue watching hides it at once and commits after the undo window`() = runTest {
        val vm = createViewModel()
        continueWatching.value = listOf(watching(videoId = 1))
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ContinueWatchingRemoveRequested(watching(videoId = 1)))

        assertTrue(vm.currentState.continueWatching.isEmpty())
        assertTrue(effects.single() is Effect.ShowContinueWatchingUndo)
        coVerify(exactly = 0) { removeCachedContinueWatching(any()) }

        testScheduler.advanceTimeBy(6_000)
        testScheduler.runCurrent()

        coVerify(exactly = 1) { removeCachedContinueWatching(5) }
        assertTrue(vm.currentState.pendingContinueWatchingRemovalIds.isEmpty())
    }

    @Test
    fun `failed continue watching removal restores the entry and reports error`() = runTest {
        val vm = createViewModel()
        continueWatching.value = listOf(watching(videoId = 1))
        coEvery { removeCachedContinueWatching(5) } throws IllegalStateException("disk")
        every { errorHandler.parse(any(), any(), any(), any()) } returns ErrorItem("Error", "Removal failed")
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ContinueWatchingRemoveRequested(watching(videoId = 1)))
        assertTrue(vm.currentState.continueWatching.isEmpty())
        testScheduler.advanceTimeBy(6_000)
        testScheduler.runCurrent()

        assertEquals(1, vm.currentState.continueWatching.size)
        assertTrue(vm.currentState.pendingContinueWatchingRemovalIds.isEmpty())
        assertEquals(UiText.Plain("Removal failed"), (effects.last() as Effect.ShowToast).message)
        verify(exactly = 1) { errorHandler.parse(any(), owner = "HomeViewModel") }
    }

    @Test
    fun `undoing continue watching removal restores the entry without removing`() {
        val vm = createViewModel()
        continueWatching.value = listOf(watching(videoId = 1))

        vm.setEvent(Event.ContinueWatchingRemoveRequested(watching(videoId = 1)))
        vm.setEvent(Event.ContinueWatchingRemoveUndone(5))
        testScheduler.advanceTimeBy(6_000)
        testScheduler.runCurrent()

        assertEquals(1, vm.currentState.continueWatching.size)
        coVerify(exactly = 0) { removeCachedContinueWatching(any()) }
    }

    @Test
    fun `continue watching list is mirrored`() {
        val vm = createViewModel()

        continueWatching.value = listOf(watching(videoId = 1))

        assertTrue(vm.currentState.isContinueWatchingLoaded)
        assertEquals(1, vm.currentState.continueWatching.size)
    }

    @Test
    fun `resume syncs only the continue watching part of the cached feed`() {
        val vm = createViewModel()
        val newItem = watching(videoId = 3)
        coEvery { getCachedHomeFeed() } returns feed().copy(continueWatchingItems = listOf(newItem))

        vm.setEvent(Event.ScreenResumed)

        assertEquals(listOf(newItem), vm.currentState.feed?.continueWatchingItems)
    }

    @Test
    fun `hiding a recommendation removes it and offers an undo`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.RecommendationHideRequested(1))

        assertEquals(listOf(2), vm.currentState.feed?.recommendationIds())
        assertTrue(vm.currentState.pendingRecommendationIds.isEmpty())
        assertEquals(1, effects.size)
        assertTrue(effects.single() is Effect.ShowRecommendationUndo)
        verify(exactly = 1) { analytics.eventRecommendationHidden(1, "Title 1") }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `duplicate hide is reserved while account id is still loading`() {
        val account = MutableSharedFlow<Int>(extraBufferCapacity = 1)
        every { settingsStore.yaniUserId } returns account
        val response = CompletableDeferred<Boolean>()
        coEvery { setAnimeRecommendationIgnored(1, true) } coAnswers { response.await() }
        val vm = createViewModel()
        vm.setEvent(Event.RecommendationHideRequested(1))
        vm.setEvent(Event.RecommendationHideRequested(1))
        assertTrue(1 in vm.currentState.pendingRecommendationIds)
        coVerify(exactly = 0) { setAnimeRecommendationIgnored(1, true) }
        assertTrue(account.tryEmit(USER_ID))
        testScheduler.runCurrent()
        coVerify(exactly = 1) { setAnimeRecommendationIgnored(1, true) }
        response.complete(true)
        testScheduler.runCurrent()
        assertTrue(vm.currentState.pendingRecommendationIds.isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `in flight hide survives preference emissions and failure reconciles latest preference`() {
        val response = CompletableDeferred<Boolean>()
        coEvery { setAnimeRecommendationIgnored(1, true) } coAnswers { response.await() }
        val vm = createViewModel()
        vm.setEvent(Event.RecommendationHideRequested(1))
        assertEquals(listOf(2), vm.currentState.feed?.recommendationIds())
        hiddenIds.value = setOf(2)
        testScheduler.runCurrent()
        assertEquals(emptyList<Int>(), vm.currentState.feed?.recommendationIds())
        response.complete(false)
        testScheduler.runCurrent()
        assertEquals(listOf(1), vm.currentState.feed?.recommendationIds())
    }

    @Test
    fun `rejected hide rolls the recommendation back and shows a toast`() = runTest {
        coEvery { setAnimeRecommendationIgnored(1, true) } returns false
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.RecommendationHideRequested(1))

        assertEquals(listOf(1, 2), vm.currentState.feed?.recommendationIds())
        assertTrue(effects.single() is Effect.ShowToast)
    }

    @Test
    fun `guest cannot hide a recommendation`() = runTest {
        userId.value = 0
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.RecommendationHideRequested(1))

        assertEquals(listOf(1, 2), vm.currentState.feed?.recommendationIds())
        assertTrue(effects.single() is Effect.ShowToast)
        coVerify(exactly = 0) { setAnimeRecommendationIgnored(any(), any()) }
    }

    @Test
    fun `restore returns the recommendation`() {
        hiddenIds.value = setOf(1)
        val vm = createViewModel()
        assertEquals(listOf(2), vm.currentState.feed?.recommendationIds())

        vm.setEvent(Event.RecommendationRestoreRequested(1))

        assertEquals(listOf(1, 2), vm.currentState.feed?.recommendationIds())
        verify(exactly = 1) { analytics.eventRecommendationRestored(1, "Title 1") }
    }

    @Test
    fun `support prompt is shown once the waiting period has passed`() {
        supportPrompt.value = SupportPromptSnapshot(dismissed = false, firstEligibleTimeMs = 0L)

        val vm = createViewModel()

        assertTrue(vm.currentState.supportPromptVisible)
        vm.setEvent(Event.SupportPromptDismissed)
        assertFalse(vm.currentState.supportPromptVisible)
        coVerify(atLeast = 1) { settingsStore.dismissSupportPrompt() }
    }

    @Test
    fun `dismissed support prompt stays hidden`() {
        val vm = createViewModel()

        assertFalse(vm.currentState.supportPromptVisible)
    }

    @Test
    fun `community prompt is shown once after two days and remembered`() {
        communityPrompt.value = CommunityPromptSnapshot(dismissed = false, firstUseTimeMs = 0L)

        val vm = createViewModel()

        assertTrue(vm.currentState.communityPromptVisible)
        coVerify(exactly = 1) { settingsStore.dismissCommunityPrompt() }
        vm.setEvent(Event.CommunityPromptDismissed)
        assertFalse(vm.currentState.communityPromptVisible)
    }

    @Test
    fun `community prompt is not shown before two days or when dismissed`() {
        communityPrompt.value = CommunityPromptSnapshot(
            dismissed = false,
            firstUseTimeMs = System.currentTimeMillis(),
        )
        assertFalse(createViewModel().currentState.communityPromptVisible)

        communityPrompt.value = CommunityPromptSnapshot(dismissed = true, firstUseTimeMs = 0L)
        assertFalse(createViewModel().currentState.communityPromptVisible)
    }

    @Test
    fun `community prompt waits while the announcement is visible`() {
        every { featureToggleProvider.getString(FeatureFlags.announcementId) } returns "7"
        every { featureToggleProvider.getString(FeatureFlags.announcementMessage) } returns "Hello"
        communityPrompt.value = CommunityPromptSnapshot(dismissed = false, firstUseTimeMs = 0L)

        val vm = createViewModel()
        assertFalse(vm.currentState.communityPromptVisible)

        vm.setEvent(Event.AnnouncementDismissed)
        assertTrue(vm.currentState.communityPromptVisible)
    }

    @Test
    fun `joining the community opens telegram and closes the prompt`() = runTest {
        communityPrompt.value = CommunityPromptSnapshot(dismissed = false, firstUseTimeMs = 0L)
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.CommunityPromptJoinClicked)

        assertFalse(vm.currentState.communityPromptVisible)
        assertEquals(Effect.OpenUri("https://t.me/etozhesandy_dev"), effects.single())
    }

    @Test
    fun `boosty prompt is shown once after fourteen days and remembered`() {
        boostyPrompt.value = BoostyPromptSnapshot(dismissed = false, installTimeMs = 0L)

        val vm = createViewModel()

        assertTrue(vm.currentState.boostyPromptVisible)
        coVerify(exactly = 1) { settingsStore.dismissBoostyPrompt() }
        vm.setEvent(Event.BoostyPromptDismissed)
        assertFalse(vm.currentState.boostyPromptVisible)
    }

    @Test
    fun `boosty prompt is not shown before fourteen days or when dismissed`() {
        boostyPrompt.value = BoostyPromptSnapshot(
            dismissed = false,
            installTimeMs = System.currentTimeMillis(),
        )
        assertFalse(createViewModel().currentState.boostyPromptVisible)

        boostyPrompt.value = BoostyPromptSnapshot(dismissed = true, installTimeMs = 0L)
        assertFalse(createViewModel().currentState.boostyPromptVisible)
    }

    @Test
    fun `boosty prompt waits behind the community prompt`() {
        communityPrompt.value = CommunityPromptSnapshot(dismissed = false, firstUseTimeMs = 0L)
        boostyPrompt.value = BoostyPromptSnapshot(dismissed = false, installTimeMs = 0L)

        val vm = createViewModel()
        assertTrue(vm.currentState.communityPromptVisible)
        assertFalse(vm.currentState.boostyPromptVisible)

        vm.setEvent(Event.CommunityPromptDismissed)
        assertTrue(vm.currentState.boostyPromptVisible)
    }

    @Test
    fun `supporting on boosty opens the page and closes the prompt`() = runTest {
        boostyPrompt.value = BoostyPromptSnapshot(dismissed = false, installTimeMs = 0L)
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.BoostyPromptSupportClicked)

        assertFalse(vm.currentState.boostyPromptVisible)
        assertEquals(Effect.OpenUri("https://boosty.to/etozhesandy"), effects.single())
    }

    @Test
    fun `enabled announcement is shown and remembered once dismissed`() {
        every { featureToggleProvider.getString(FeatureFlags.announcementId) } returns "7"
        every { featureToggleProvider.getString(FeatureFlags.announcementMessage) } returns "Hello"
        every { featureToggleProvider.getString(FeatureFlags.announcementTitle) } returns " "
        val vm = createViewModel()

        val announcement = vm.currentState.announcement
        assertEquals("7", announcement?.id)
        assertEquals("Hello", announcement?.message)
        assertNull(announcement?.title)

        vm.setEvent(Event.AnnouncementDismissed)

        assertNull(vm.currentState.announcement)
        coVerify(exactly = 1) { settingsStore.markAnnouncementSeen("7") }
    }

    @Test
    fun `disabled or already seen announcement is not shown`() {
        every { featureToggleProvider.getString(FeatureFlags.announcementId) } returns "0"
        every { featureToggleProvider.getString(FeatureFlags.announcementMessage) } returns "Hello"
        assertNull(createViewModel().currentState.announcement)

        every { featureToggleProvider.getString(FeatureFlags.announcementId) } returns "7"
        every { settingsStore.lastSeenAnnouncementId } returns flowOf("7")
        assertNull(createViewModel().currentState.announcement)
    }

    @Test
    fun `targeted announcement follows config updates and remembers only user dismissal`() {
        val activations = MutableStateFlow(1L)
        every { featureToggleUpdateObserver.updates } returns activations
        val seen = MutableStateFlow("")
        every { settingsStore.lastSeenAnnouncementId } returns seen
        coEvery { settingsStore.markAnnouncementSeen(any()) } coAnswers { seen.value = firstArg() }
        var config = """{"id":"targeted","message":"Update","versionRule":"< 1.32.0"}"""
        every { featureToggleProvider.getString(FeatureFlags.announcementV2) } answers { config }
        every { featureToggleProvider.getString(FeatureFlags.announcementId) } returns "legacy"
        every { featureToggleProvider.getString(FeatureFlags.announcementMessage) } returns "Everyone"

        val vm = createViewModel()
        assertEquals("targeted", vm.currentState.announcement?.id)

        config = config.replace("1.32.0", "1.31.0")
        activations.value++
        assertNull(vm.currentState.announcement)
        coVerify(exactly = 0) { settingsStore.markAnnouncementSeen(any()) }

        config = "{invalid"
        activations.value++
        assertNull(vm.currentState.announcement)

        config = """{"id":"targeted","message":"Update","versionRule":"= 1.31.0","title":"Version","button":"OK"}"""
        activations.value++
        assertEquals("Version", vm.currentState.announcement?.title)
        assertEquals("OK", vm.currentState.announcement?.buttonText)
        vm.setEvent(Event.AnnouncementDismissed)
        assertEquals("targeted", seen.value)

        activations.value++
        assertNull(vm.currentState.announcement)
        val recreated = createViewModel()
        assertNull(recreated.currentState.announcement)

        config = config.replace("targeted", "next")
        activations.value++
        assertEquals("next", recreated.currentState.announcement?.id)
    }

    @Test
    fun `continue watching without a playable target opens the details`() {
        val vm = createViewModel()

        vm.setEvent(Event.ContinueWatchingSelected(watching()))

        verify(exactly = 1) { detailsNavigator.getDetailsDest(5) }
        verify(exactly = 1) { nav.navigate(navKey) }
        coVerify(exactly = 0) { resolveContinueWatchingLaunch(any(), any()) }
    }

    @Test
    fun `missing suggested next episode shows a toast and opens the details`() = runTest {
        every { settingsStore.yaniUserId } returns flowOf(0)
        coEvery { resolveContinueWatchingLaunch(any(), any()) } returns null
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ContinueWatchingSelected(watching(episode = "13")))

        assertEquals(
            Effect.ShowToast(UiText.Plain("res${Res.string.home_next_episode_unavailable_toast}:13")),
            effects.single(),
        )
        verify(exactly = 1) { detailsNavigator.getDetailsDest(5) }
        verify(exactly = 1) { nav.navigate(navKey) }
        assertNull(vm.currentState.launchingContinueWatchingAnimeId)
    }

    @Test
    fun `navigation events open their destinations`() {
        val vm = createViewModel()

        vm.setEvent(Event.AnimeSelected(3))
        vm.setEvent(Event.CollectionSelected(4))
        vm.setEvent(Event.CollectionsCatalogSelected)
        vm.setEvent(Event.ScheduleSelected)
        vm.setEvent(Event.ReviewsSelected)

        verify(exactly = 5) { nav.navigate(navKey) }
        verify(exactly = 1) { detailsNavigator.getDetailsDest(3) }
        verify(exactly = 1) { collectionNavigator.getCollectionDest(4) }
    }

    @Test
    fun `new episodes section is built from the schedule and the selected lists`() {
        coEvery { getRecentlyAiredSchedule(any()) } returns listOf(item(1), item(2))
        every { observeLibraryNewEpisodeAnimeIds(any()) } returns flowOf(setOf(2))

        val sections = createViewModel().currentState.feed?.sections

        assertEquals(HomeFeedSectionType.MY_NEW_EPISODES, sections?.first()?.type)
        assertEquals(listOf(2), sections?.first()?.items?.map { it.id })
    }

    @Test
    fun `blocks in state follow the settings order and skip disabled ones`() {
        every { settingsStore.homeBlocks } returns flowOf(
            listOf(
                HomeBlockConfig(HomeBlockKind.COLLECTIONS),
                HomeBlockConfig(HomeBlockKind.HERO, enabled = false),
                HomeBlockConfig(HomeBlockKind.RECOMMENDATIONS),
            ),
        )

        assertEquals(
            listOf(HomeBlockKind.COLLECTIONS, HomeBlockKind.RECOMMENDATIONS),
            createViewModel().currentState.blocks,
        )
    }

    @Test
    fun `new episodes section is absent when the setting is off`() {
        coEvery { getRecentlyAiredSchedule(any()) } returns listOf(item(1))
        every { observeLibraryNewEpisodeAnimeIds(any()) } returns flowOf(setOf(1))
        every { settingsStore.homeBlocks } returns flowOf(
            HomeBlockConfig.default.map {
                if (it.kind == HomeBlockKind.MY_NEW_EPISODES) it.copy(enabled = false) else it
            },
        )

        val types = createViewModel().currentState.feed?.sections?.map { it.type }

        assertEquals(listOf(HomeFeedSectionType.RECOMMENDATIONS), types)
    }

    @Test
    fun `a failed schedule leaves the rest of the feed alone`() {
        coEvery { getRecentlyAiredSchedule(any()) } throws IllegalStateException("boom")
        every { observeLibraryNewEpisodeAnimeIds(any()) } returns flowOf(setOf(1))

        val state = createViewModel().currentState

        assertNull(state.error)
        assertEquals(listOf(HomeFeedSectionType.RECOMMENDATIONS), state.feed?.sections?.map { it.type })
    }

    @Test
    fun `watched titles leave the new episodes section `() {
        coEvery { getRecentlyAiredSchedule(any()) } returns listOf(item(1).copy(episodeNumber = 3))
        every { observeLibraryNewEpisodeAnimeIds(any()) } returns flowOf(setOf(1))
        every { observeWatchedEpisodes() } returns flowOf(mapOf(1 to setOf(3)))

        val types = createViewModel().currentState.feed?.sections?.map { it.type }

        assertEquals(listOf(HomeFeedSectionType.RECOMMENDATIONS), types)
    }

    @Test
    fun `search in the top bar opens the catalog search`() {
        val vm = createViewModel()

        vm.setEvent(Event.SearchSelected)

        verify(exactly = 1) { catalogSearchOpener.openSearch() }
    }

    @Test
    fun `initial load error retries automatically when connectivity returns`() {
        isOffline.value = true
        coEvery { getHomeFeed() } throws IllegalStateException("offline")

        val vm = createViewModel()
        assertNotNull(vm.currentState.error)
        assertNull(vm.currentState.feed)

        coEvery { getHomeFeed() } returns feed()
        isOffline.value = false

        assertNull(vm.currentState.error)
        assertNotNull(vm.currentState.feed)
        coVerify(exactly = 2) { getHomeFeed() }
    }

    @Test
    fun `initial load error retries on screen resume when online`() {
        coEvery { getHomeFeed() } throws IllegalStateException("transient")

        val vm = createViewModel()
        assertNotNull(vm.currentState.error)
        assertNull(vm.currentState.feed)

        coEvery { getHomeFeed() } returns feed()
        vm.setEvent(Event.ScreenResumed)

        assertNull(vm.currentState.error)
        assertNotNull(vm.currentState.feed)
        coVerify(exactly = 2) { getHomeFeed() }
    }

    @Test
    fun `connectivity recovery does not reload when feed is already loaded`() {
        val vm = createViewModel()
        assertNotNull(vm.currentState.feed)

        isOffline.value = true
        isOffline.value = false

        coVerify(exactly = 1) { getHomeFeed() }
    }

    private companion object {
        const val USER_ID = 5
    }
}
