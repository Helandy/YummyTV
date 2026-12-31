package su.afk.yummy.tv.feature.details.details

import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.anime.AnimeScreenshot
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SourceStarsSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.core.testing.collectEmissions
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.catalog.model.SearchItem
import su.afk.yummy.tv.domain.catalog.repository.SearchRepository
import su.afk.yummy.tv.domain.catalog.usecase.GetRandomAnimeUseCase
import su.afk.yummy.tv.domain.library.model.AnimeLibraryState
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.animeDetails
import su.afk.yummy.tv.feature.details.details.DetailsState.Event
import su.afk.yummy.tv.feature.details.details.handler.DetailsExtrasHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryMutationResult
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayerNavigationHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsScreenDataHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideoHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideosResult
import su.afk.yummy.tv.feature.details.details.handler.DetailsWatchTarget
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.handler.playback
import su.afk.yummy.tv.feature.details.details.model.DetailsCollections
import su.afk.yummy.tv.feature.details.details.model.DetailsRatingOverview
import su.afk.yummy.tv.feature.details.details.model.SubscriptionOption
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.utils.DETAILS_ONBOARDING_TOUR_ID
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator

class DetailsViewModelTest : BaseUnitTest() {

    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val nav: INavigationManager = mockk(relaxed = true)
    private val permissionRequested = MutableStateFlow(false)
    private val sectionsHintDismissed = MutableStateFlow(false)
    private val onboardingToursSeen = MutableStateFlow(emptySet<String>())
    private val episodePushPromptShown = MutableStateFlow(false)
    private val episodePushEnabled = MutableStateFlow(true)
    private val episodePushSettingsStore: EpisodePushSettingsStore = mockk(relaxed = true) {
        every { enabled } returns episodePushEnabled
    }
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore = mockk(relaxed = true) {
        every { notificationPermissionRequested } returns permissionRequested
        every { episodePushPromptShown } returns this@DetailsViewModelTest.episodePushPromptShown
        every { continueDubbingHintDismissed } returns MutableStateFlow(false)
        every { detailsSectionsHintDismissed } returns sectionsHintDismissed
        every { onboardingToursSeen } returns this@DetailsViewModelTest.onboardingToursSeen
    }
    private val detailsNavigator: IDetailsNavigator = mockk()
    private val commentsNavigator: ICommentsNavigator = mockk()
    private val reviewsNavigator: IReviewsNavigator = mockk()
    private val collectionNavigator: ICollectionNavigator = mockk()
    private val bloggerVideosNavigator: IBloggerVideosNavigator = mockk()
    private val catalogSearchOpener: ICatalogSearchOpener = mockk(relaxed = true)
    private val imageViewNavigator: IImageViewNavigator = mockk()
    private val screenDataHandler: DetailsScreenDataHandler = mockk()
    private val libraryHandler: DetailsLibraryHandler = mockk()
    private val videoHandler: DetailsVideoHandler = mockk()
    private val subscriptionHandler: DetailsSubscriptionHandler = mockk()
    private val playerNavigationHandler: DetailsPlayerNavigationHandler = mockk()
    private val sourceStars: SourceStarsSettingsStore = mockk(relaxed = true)
    private val extrasHandler: DetailsExtrasHandler = mockk()
    private val randomAnimeRepository: SearchRepository = mockk()
    private val userRating = MutableStateFlow<Int?>(null)
    private val detailsSections = MutableStateFlow<List<DetailsSectionKind>>(DetailsSectionKind.entries)
    private val tracker: AnalyticsTracker = mockk(relaxed = true)

    private val session = MutableStateFlow(AccountSession(isAuthorized = false, userId = 0))
    private val libraryState = MutableStateFlow(AnimeLibraryState(isInLibrary = false, isFavorite = false))
    private val navKey: NavKey = mockk()
    private val video = AnimeVideo(
        id = 1,
        episode = "1",
        dubbing = "Anidub",
        player = "Kodik",
        playerId = 1,
        iframeUrl = "https://player/1",
        durationSeconds = 1_400,
    )

    @Before
    fun setUp() {
        every { sourceStars.starredDubbings } returns MutableStateFlow(emptySet())
        every { sourceStars.starredBalancers } returns MutableStateFlow(emptySet())
        coEvery { playerNavigationHandler.confirmOpen(any()) } returns true
        every { screenDataHandler.yaniUserId } returns flowOf(0)
        every { screenDataHandler.detailsSections } returns detailsSections
        every { screenDataHandler.minimalDetails } returns flowOf(false)
        every { screenDataHandler.anime4kDubbing(any()) } returns flowOf(null)
        every { screenDataHandler.observeLibraryState(any()) } returns libraryState
        every { screenDataHandler.observeWatchProgress(any()) } returns flowOf(emptyList())
        every { screenDataHandler.observeUserRating(any()) } returns userRating
        coEvery { extrasHandler.loadTrailers(any(), any()) } returns emptyList()
        coEvery { extrasHandler.loadCollections(any()) } returns DetailsCollections()
        coEvery { extrasHandler.loadEpisodeFrames(any()) } returns AnimeEpisodeFrames()
        coEvery { extrasHandler.loadRatingOverview(any()) } returns null
        every { screenDataHandler.observeAccountSession() } returns session
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns
            Result.success(animeDetails(id = ANIME_ID, title = "Anime"))
        coEvery { screenDataHandler.refreshLibraryMetadata(any(), any(), any(), any()) } returns Unit
        coEvery { videoHandler.loadCached(any(), any()) } returns null
        coEvery { videoHandler.load(any(), any()) } returns Result.success(videosResult())
        coEvery { videoHandler.refresh(any(), any()) } returns Result.success(videosResult())
        coEvery { libraryHandler.refreshAuthorizedState(any()) } returns Result.success(null)
        every { subscriptionHandler.pendingSubscriptionStates(any()) } returns emptyMap()
        every { detailsNavigator.getDetailsDest(any()) } returns navKey
        every { detailsNavigator.getRandomDetailsDest(any()) } returns navKey
        every { detailsNavigator.getFullDetailsDest(any()) } returns navKey
        every { detailsNavigator.getRelationDest(any(), any(), any()) } returns navKey
        every { detailsNavigator.getEpisodesDest(any(), any()) } returns navKey
        every { detailsNavigator.getEpisodeDubbingsDest(any(), any()) } returns navKey
        every { detailsNavigator.getTrailersDest(any()) } returns navKey
        every { detailsNavigator.getSimilarDest(any()) } returns navKey
        every { detailsNavigator.getRatingDest(any()) } returns navKey
        every { detailsNavigator.getSubscriptionsDest(any()) } returns navKey
        every { commentsNavigator.getAnimeCommentsDest(any(), any()) } returns navKey
        every { reviewsNavigator.list(any()) } returns navKey
        every { collectionNavigator.getCollectionDest(any()) } returns navKey
        every { bloggerVideosNavigator.anime(any()) } returns navKey
    }

    private val viewModels = mutableListOf<DetailsViewModel>()

    // Завершаем фоновые подписки до сброса Dispatchers.Main в BaseUnitTest.
    @After
    fun stopViewModels() = runBlocking {
        viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() }
    }

    private fun createViewModel(fromRandom: Boolean = false) = DetailsViewModel(
        animeId = ANIME_ID,
        fromRandom = fromRandom,
        errorHandler = errorHandler,
        retryStorage = retryStorage,
        nav = nav,
        detailsNavigator = detailsNavigator,
        commentsNavigator = commentsNavigator,
        reviewsNavigator = reviewsNavigator,
        collectionNavigator = collectionNavigator,
        bloggerVideosNavigator = bloggerVideosNavigator,
        catalogSearchOpener = catalogSearchOpener,
        imageViewNavigator = imageViewNavigator,
        screenDataHandler = screenDataHandler,
        libraryHandler = libraryHandler,
        videoHandler = videoHandler,
        subscriptionHandler = subscriptionHandler,
        playerNavigationHandler = playerNavigationHandler.playback(nav),
        sourceStars = SourceStarsHandler(sourceStars),
        extrasHandler = extrasHandler,
        getRandomAnime = GetRandomAnimeUseCase(randomAnimeRepository),
        analytics = DetailsAnalytics(tracker),
        appLifecycleSettingsStore = appLifecycleSettingsStore,
        episodePushSettingsStore = episodePushSettingsStore,
        progressDispatcher = mainDispatcherRule.dispatcher,
    ).also { viewModels.add(it) }

    private fun videosResult(vararg subscriptions: SubscriptionOption) = DetailsVideosResult(
        videos = listOf(video),
        videosState = VideosUiState.Content(persistentListOf(video)),
        subscriptions = subscriptions.toList(),
    )

    private fun option(
        key: String,
        subscribed: Boolean = false,
    ) = SubscriptionOption(
        key = key,
        playerId = 1,
        player = "Kodik",
        dubbing = key,
        episodesCount = 1,
        subscriptionVideoId = 10,
        isSubscribed = subscribed,
    )

    @Test
    fun `random button is available only on details opened from the random button`() {
        assertFalse(createViewModel().currentState.isRandomAnimeEnabled)
        assertTrue(createViewModel(fromRandom = true).currentState.isRandomAnimeEnabled)
    }

    @Test
    fun `random button replaces the current details with a new random one`() {
        coEvery { randomAnimeRepository.getRandomAnime() } returns
            SearchItem(id = 42, title = "Random", poster = null, rating = null, year = null)
        val viewModel = createViewModel(fromRandom = true)

        viewModel.setEvent(DetailsState.Event.RandomAnimeSelected)

        verify(exactly = 1) { detailsNavigator.getRandomDetailsDest(42) }
        verify(exactly = 1) { nav.replace(navKey) }
        verify(exactly = 0) { nav.navigate(any()) }
        assertFalse(viewModel.currentState.isRandomAnimeLoading)
    }

    @Test
    fun `loads the details and the videos`() {
        val state = createViewModel().currentState

        assertFalse(state.isLoading)
        assertEquals("Anime", state.details?.title)
        assertTrue(state.videosState is VideosUiState.Content)
        assertFalse(state.isWatchDataLoading)
    }

    @Test
    fun `onboarding tour shows once the details have loaded`() {
        assertTrue(createViewModel().currentState.showOnboardingTour)
        assertFalse(DetailsState.State(onboardingTourPending = true, isLoading = true).showOnboardingTour)
        assertFalse(DetailsState.State(onboardingTourPending = true, isLoading = false).showOnboardingTour)
    }

    @Test
    fun `onboarding tour is shown once and not repeated`() {
        val viewModel = createViewModel()
        assertTrue(viewModel.currentState.showOnboardingTour)

        onboardingToursSeen.value = setOf(DETAILS_ONBOARDING_TOUR_ID)
        assertFalse(viewModel.currentState.showOnboardingTour)
    }

    @Test
    fun `finished onboarding tour is persisted`() {
        createViewModel().setEvent(DetailsState.Event.OnboardingTourFinished)

        coVerify(exactly = 1) { appLifecycleSettingsStore.markOnboardingTourSeen(DETAILS_ONBOARDING_TOUR_ID) }
    }

    @Test
    fun `watch data counts as loading until the videos arrive`() {
        assertTrue(DetailsState.State(videosState = VideosUiState.NotLoaded).isWatchDataLoading)
        assertTrue(DetailsState.State(videosState = VideosUiState.Loading).isWatchDataLoading)
        assertTrue(
            DetailsState.State(videosState = VideosUiState.Empty, isProgressRefreshing = true).isWatchDataLoading,
        )
        assertFalse(DetailsState.State(videosState = VideosUiState.Empty).isWatchDataLoading)
    }

    @Test
    fun `trailers and rating overview load lazily when sections become visible`() {
        val trailer = AnimeTrailer(iframeUrl = "https://www.youtube.com/embed/abc")
        val overview = DetailsRatingOverview(average = 8.0, votes = 3)
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns
            Result.success(animeDetails(id = ANIME_ID).copy(trailersCount = 1))
        coEvery { extrasHandler.loadTrailers(ANIME_ID, any()) } returns listOf(trailer)
        coEvery { extrasHandler.loadRatingOverview(ANIME_ID) } returns overview

        val vm = createViewModel()
        assertTrue(vm.currentState.trailers.isEmpty())
        assertEquals(null, vm.currentState.ratingOverview)
        coVerify(exactly = 0) { extrasHandler.loadTrailers(any(), any()) }
        coVerify(exactly = 0) { extrasHandler.loadRatingOverview(any()) }

        vm.setEvent(Event.TrailersSectionVisible)
        vm.setEvent(Event.RatingSectionVisible)
        // Повторные события видимости не вызывают дублирующие запросы.
        vm.setEvent(Event.TrailersSectionVisible)
        vm.setEvent(Event.RatingSectionVisible)

        assertEquals(listOf(trailer), vm.currentState.trailers)
        assertEquals(overview, vm.currentState.ratingOverview)
        assertFalse(vm.currentState.isTrailersLoading)
        assertFalse(vm.currentState.isRatingOverviewLoading)
        assertTrue(vm.currentState.isRatingOverviewLoaded)
        coVerify(exactly = 1) { extrasHandler.loadTrailers(ANIME_ID, any()) }
        coVerify(exactly = 1) { extrasHandler.loadRatingOverview(ANIME_ID) }
    }

    @Test
    fun `episode frames lead the screenshots and yani is the last fallback`() {
        val yani = listOf(AnimeScreenshot(id = 1, episode = null, url = "yani"))
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns
            Result.success(animeDetails(id = ANIME_ID, screenshots = yani))
        coEvery { extrasHandler.loadEpisodeFrames(ANIME_ID) } returns AnimeEpisodeFrames(tmdbStillUrls = listOf("s1"))

        val state = createViewModel().currentState

        assertEquals(listOf("s1"), state.screenshots.map { it.url })
        assertEquals(listOf("yani"), state.screenshots.single().fallbackUrls)
    }

    @Test
    fun `without TMDB frames the yani screenshots stay`() {
        val yani = listOf(AnimeScreenshot(id = 1, episode = null, url = "yani"))
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns
            Result.success(animeDetails(id = ANIME_ID, screenshots = yani))

        val state = createViewModel().currentState

        assertEquals(yani, state.screenshots)
    }

    @Test
    fun `episode frame opens the gallery of episode frames`() {
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns
            Result.success(animeDetails(id = ANIME_ID, screenshots = listOf(AnimeScreenshot(1, null, "yani"))))
        coEvery { extrasHandler.loadEpisodeFrames(ANIME_ID) } returns
            AnimeEpisodeFrames(tmdbStillUrls = listOf("s1", "s2"))
        every { imageViewNavigator.galleryWithFallbacks(any(), any(), any()) } returns navKey
        val vm = createViewModel()

        vm.setEvent(Event.ScreenshotSelected(1))

        verify { imageViewNavigator.galleryWithFallbacks(listOf("s1", "s2"), 1, any()) }
    }

    @Test
    fun `collections badge loads lazily when collections section becomes visible`() {
        coEvery { extrasHandler.loadCollections(ANIME_ID) } returns DetailsCollections(badge = "20+")

        val vm = createViewModel()
        assertEquals(null, vm.currentState.collectionsBadge)
        coVerify(exactly = 0) { extrasHandler.loadCollections(any()) }

        vm.setEvent(Event.CollectionsSectionVisible)
        vm.setEvent(Event.CollectionsSectionVisible)

        assertEquals("20+", vm.currentState.collectionsBadge)
        coVerify(exactly = 1) { extrasHandler.loadCollections(ANIME_ID) }
    }

    @Test
    fun `disabled details sections are not loaded even on visibility events`() {
        detailsSections.value = listOf(DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION)
        val vm = createViewModel()

        vm.setEvent(Event.TrailersSectionVisible)
        vm.setEvent(Event.RatingSectionVisible)
        vm.setEvent(Event.CollectionsSectionVisible)

        coVerify(exactly = 0) { extrasHandler.loadTrailers(any(), any()) }
        coVerify(exactly = 0) { extrasHandler.loadRatingOverview(any()) }
        coVerify(exactly = 0) { extrasHandler.loadCollections(any()) }
    }

    @Test
    fun `changed user rating refreshes the rating overview only after it was requested`() {
        val refreshed = DetailsRatingOverview(average = 9.0, votes = 4)
        coEvery { extrasHandler.loadRatingOverview(ANIME_ID) } returns refreshed
        val vm = createViewModel()

        userRating.value = 8
        coVerify(exactly = 0) { extrasHandler.loadRatingOverview(ANIME_ID) }

        vm.setEvent(Event.RatingSectionVisible)
        userRating.value = 9

        assertEquals(refreshed, vm.currentState.ratingOverview)
        // Ленивая загрузка + обновление после смены оценки.
        coVerify(exactly = 2) { extrasHandler.loadRatingOverview(ANIME_ID) }
    }

    @Test
    fun `screenshot from the details row opens the gallery at its index`() {
        val screenshots = listOf(
            AnimeScreenshot(id = 1, episode = null, url = "f1"),
            AnimeScreenshot(id = 2, episode = null, url = "f2"),
        )
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns
            Result.success(animeDetails(id = ANIME_ID, screenshots = screenshots))
        every { imageViewNavigator.galleryWithFallbacks(any(), any(), any()) } returns navKey
        val vm = createViewModel()

        vm.setEvent(Event.ScreenshotSelected(1))

        verify { imageViewNavigator.galleryWithFallbacks(listOf("f1", "f2"), 1, any()) }
        verify { nav.navigate(navKey) }
    }

    @Test
    fun `share sends the site link of the title`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(Event.ShareSelected)

        assertEquals(
            listOf(DetailsState.Effect.ShareAnime(title = "Anime", url = "https://ru.yummyani.me/catalog/item/url")),
            effects,
        )
    }

    @Test
    fun `cached videos are used without a network request for a guest`() {
        coEvery { videoHandler.loadCached(any(), any()) } returns videosResult()

        createViewModel()

        coVerify(exactly = 0) { videoHandler.load(any(), any()) }
    }

    @Test
    fun `opening signed in does not force a videos refresh on the first session emission`() {
        session.value = AccountSession(isAuthorized = true, userId = 1)

        createViewModel()

        coVerify(exactly = 1) { videoHandler.load(ANIME_ID, any()) }
        coVerify(exactly = 0) { videoHandler.refresh(any(), any()) }
    }

    @Test
    fun `signed in user with cached videos revalidates through the TTL aware load`() {
        coEvery { videoHandler.loadCached(any(), any()) } returns videosResult()
        session.value = AccountSession(isAuthorized = true, userId = 1)

        createViewModel()

        coVerify(exactly = 1) { videoHandler.load(ANIME_ID, any()) }
        coVerify(exactly = 0) { videoHandler.refresh(any(), any()) }
    }

    @Test
    fun `failed load shows the message and retry recovers`() {
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns Result.failure(IllegalStateException("boom"))
        val vm = createViewModel()
        assertEquals("boom", (vm.currentState.error as UiText.Failure).cause.message)
        coEvery { screenDataHandler.loadDetails(ANIME_ID) } returns Result.success(animeDetails(id = ANIME_ID))

        vm.setEvent(Event.RetrySelected)

        assertNull(vm.currentState.error)
        assertNotNull(vm.currentState.details)
    }

    @Test
    fun `failed videos are shown as an error state`() {
        coEvery { videoHandler.load(any(), any()) } returns Result.failure(IllegalStateException("offline"))

        val error = createViewModel().currentState.videosState as VideosUiState.Error
        assertEquals("offline", (error.message as UiText.Failure).cause.message)
    }

    @Test
    fun `library state of the store is mirrored`() {
        val vm = createViewModel()

        libraryState.value = AnimeLibraryState(isInLibrary = true, isFavorite = true)

        assertTrue(vm.currentState.isInLibrary)
        assertTrue(vm.currentState.isFavorite)
    }

    @Test
    fun `adding to the library asks for a list first`() {
        val vm = createViewModel()

        vm.setEvent(Event.LibraryToggled)
        assertTrue(vm.currentState.showLibraryListPicker)

        coEvery { libraryHandler.addToLibrary(any(), any(), any(), any(), any(), any(), any()) } returns
            DetailsLibraryMutationResult.Success
        vm.setEvent(Event.LibraryListSelected(UserAnimeList.PLANNED))

        assertFalse(vm.currentState.showLibraryListPicker)
        assertTrue(vm.currentState.isInLibrary)
        assertEquals(UserAnimeList.PLANNED, vm.currentState.libraryList)
    }

    @Test
    fun `failed add is rolled back`() {
        coEvery { libraryHandler.addToLibrary(any(), any(), any(), any(), any(), any(), any()) } returns
            DetailsLibraryMutationResult.RollbackLibrary(isInLibrary = false, libraryList = null)
        val vm = createViewModel()

        vm.setEvent(Event.LibraryListSelected(UserAnimeList.WATCHING))

        assertFalse(vm.currentState.isInLibrary)
        assertNull(vm.currentState.libraryList)
    }

    @Test
    fun `title in the library is removed by the toggle`() {
        coEvery { libraryHandler.removeFromLibrary(any(), any(), any(), any(), any(), any()) } returns
            DetailsLibraryMutationResult.Success
        libraryState.value = AnimeLibraryState(isInLibrary = true, isFavorite = false)
        val vm = createViewModel()

        vm.setEvent(Event.LibraryToggled)

        assertFalse(vm.currentState.isInLibrary)
        coVerify(exactly = 1) { libraryHandler.removeFromLibrary(ANIME_ID, any(), any(), true, false, false) }
    }

    @Test
    fun `favorite toggle is applied and can be rolled back`() {
        coEvery { libraryHandler.setFavorite(any(), any(), true, any(), any()) } returns
            DetailsLibraryMutationResult.Success
        val vm = createViewModel()

        vm.setEvent(Event.FavoriteToggled)
        assertTrue(vm.currentState.isFavorite)

        coEvery { libraryHandler.setFavorite(any(), any(), false, any(), any()) } returns
            DetailsLibraryMutationResult.RollbackFavorite(isFavorite = true)
        vm.setEvent(Event.FavoriteToggled)
        assertTrue(vm.currentState.isFavorite)
    }

    @Test
    fun `watch continues from the saved target`() {
        val source: su.afk.yummy.tv.core.model.anime.AnimeVideo = mockk(relaxed = true)
        every { videoHandler.resolveWatchTarget(any(), any(), any()) } returns DetailsWatchTarget.Continue(source)
        every {
            playerNavigationHandler.getPlayerDestination(
                any<su.afk.yummy.tv.core.model.anime.AnimeVideo>(),
                any(),
                any(),
                any(),
                any(),
            )
        } returns navKey
        val vm = createViewModel()

        vm.setEvent(Event.WatchSelected)

        verify(exactly = 1) { nav.navigate(navKey) }
    }

    @Test
    fun `holding continue opens dubbing for the displayed episode without navigating`() {
        val vm = createViewModel()

        assertTrue(vm.currentState.showContinueDubbingHint)
        vm.setEvent(Event.WatchLongClicked("missing"))
        assertTrue(vm.currentState.showContinueDubbingHint)
        vm.setEvent(Event.WatchLongClicked(video.episode))
        assertFalse(vm.currentState.showContinueDubbingHint)
        coVerify(exactly = 1) { appLifecycleSettingsStore.dismissContinueDubbingHint() }

        val picker = requireNotNull(vm.currentState.pendingDubbingSelection)
        assertEquals(video.episode, picker.episode)
        assertTrue(picker.openedByLongPress)
        verify(exactly = 0) { nav.navigate(any()) }
    }

    @Test
    fun `watch without a saved target asks for dubbing instead of opening the player`() {
        every { videoHandler.resolveWatchTarget(any(), any(), any()) } returns DetailsWatchTarget.Initial(video)
        val vm = createViewModel()

        vm.setEvent(Event.WatchSelected)

        verify(exactly = 0) { nav.navigate(any()) }
        assertFalse(vm.currentState.isWatchLaunchPending)
    }

    @Test
    fun `watch with nothing to play only clears the pending flag`() {
        every { videoHandler.resolveWatchTarget(any(), any(), any()) } returns null
        val vm = createViewModel()

        vm.setEvent(Event.WatchSelected)

        verify(exactly = 0) { nav.navigate(any()) }
        assertFalse(vm.currentState.isWatchLaunchPending)
    }

    @Test
    fun `signing in refreshes the library and the videos`() {
        val vm = createViewModel()

        session.value = AccountSession(isAuthorized = true, userId = 1)

        assertTrue(vm.currentState.isSignedIn)
        coVerify(atLeast = 1) { libraryHandler.refreshAuthorizedState(ANIME_ID) }
        coVerify(atLeast = 1) { videoHandler.refresh(ANIME_ID, any()) }
    }

    @Test
    fun `signed in user toggles a subscription`() {
        coEvery { videoHandler.load(any(), any()) } returns Result.success(videosResult(option("a")))
        coEvery { videoHandler.refresh(any(), any()) } returns Result.success(videosResult(option("a")))
        coEvery { subscriptionHandler.commitSubscriptionChange(ANIME_ID, any(), true) } returns true
        coEvery { subscriptionHandler.reloadSubscriptions(ANIME_ID) } returns
            Result.success(listOf(option("a", subscribed = true)))
        session.value = AccountSession(isAuthorized = true, userId = 1)
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionToggled("a"))

        assertTrue(vm.currentState.subscriptions.single().isSubscribed)
    }

    @Test
    fun `guest cannot toggle a subscription`() {
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionToggled("a"))

        coVerify(exactly = 0) { subscriptionHandler.commitSubscriptionChange(any(), any(), any()) }
    }

    @Test
    fun `guest subscriptions teaser opens and sign in switches to the account tab`() {
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionsSignInPromptSelected)
        assertTrue(vm.currentState.showSubscriptionsSignInPrompt)

        vm.setEvent(Event.SubscriptionsSignInPromptDismissed)
        assertFalse(vm.currentState.showSubscriptionsSignInPrompt)

        vm.setEvent(Event.SubscriptionsSignInPromptSelected)
        vm.setEvent(Event.SignInSelected)

        assertFalse(vm.currentState.showSubscriptionsSignInPrompt)
        verify(exactly = 1) { nav.switchRoot(RootTab.ACCOUNT, any()) }
    }

    @Test
    fun `balancer picker can be dismissed`() {
        val vm = createViewModel()

        vm.setEvent(Event.BalancerPickerDismissed)
        vm.setEvent(Event.DubbingPickerDismissed)

        assertNull(vm.currentState.pendingBalancerSelection)
        assertNull(vm.currentState.pendingDubbingSelection)
    }

    @Test
    fun `info sheet opens and closes`() {
        val vm = createViewModel()

        vm.setEvent(Event.InfoSelected)
        assertTrue(vm.currentState.showInfoSheet)
        vm.setEvent(Event.InfoDismissed)
        assertFalse(vm.currentState.showInfoSheet)
    }

    @Test
    fun `genre click opens genre relation screen`() {
        val vm = createViewModel()

        vm.setEvent(Event.GenreSelected(5))

        verify(exactly = 1) { detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, 5, null) }
        verify(exactly = 1) { nav.navigate(navKey) }
    }

    @Test
    fun `studio and director clicks open relation screens`() {
        val vm = createViewModel()

        vm.setEvent(Event.StudioSelected(7, "url"))
        vm.setEvent(Event.DirectorSelected(8))

        verify(exactly = 1) { detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, 7, "url") }
        verify(exactly = 1) { detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, 8, null) }
    }

    @Test
    fun `new search event opens catalog search`() {
        val vm = createViewModel()

        vm.setEvent(Event.NewSearchSelected)

        verify(exactly = 1) { catalogSearchOpener.openSearch() }
    }

    @Test
    fun `navigation events open their screens`() {
        val vm = createViewModel()

        vm.setEvent(Event.AnimeSelected(9))
        vm.setEvent(Event.FullDetailsSelected)
        vm.setEvent(Event.EpisodesSelected)
        vm.setEvent(Event.EpisodeDubbingsSelected("12"))
        vm.setEvent(Event.TrailersSelected)
        vm.setEvent(Event.SimilarSelected)
        vm.setEvent(Event.RatingScreenSelected)
        vm.setEvent(Event.CommentsSelected)
        vm.setEvent(Event.ReviewsSelected)
        vm.setEvent(Event.BloggerVideosSelected)
        vm.setEvent(Event.SubscriptionsRouteSelected)
        vm.setEvent(Event.BackSelected)

        verify(exactly = 11) { nav.navigate(navKey) }
        verify(exactly = 1) { detailsNavigator.getEpisodeDubbingsDest(ANIME_ID, "12") }
        verify(exactly = 1) { nav.back() }
        verify(exactly = 1) { detailsNavigator.getDetailsDest(9) }
    }

    @Test
    fun `permission request flag is mirrored and remembered`() {
        val vm = createViewModel()
        assertFalse(vm.currentState.notificationPermissionRequested)

        vm.setEvent(Event.NotificationPermissionRequested)
        permissionRequested.value = true

        assertTrue(vm.currentState.notificationPermissionRequested)
        coVerify(exactly = 1) { appLifecycleSettingsStore.markNotificationPermissionRequested() }
    }

    @Test
    fun `episode push prompt is offered once and not after the user disabled pushes`() {
        val vm = createViewModel()
        assertTrue(vm.currentState.episodePushPromptAvailable)

        vm.setEvent(Event.EpisodePushPromptShown)
        episodePushPromptShown.value = true

        assertFalse(vm.currentState.episodePushPromptAvailable)
        coVerify(exactly = 1) { appLifecycleSettingsStore.markEpisodePushPromptShown() }

        episodePushPromptShown.value = false
        episodePushEnabled.value = false
        assertFalse(vm.currentState.episodePushPromptAvailable)
    }

    @Test
    fun `continue hint stays hidden when the picker was previously opened by holding continue`() {
        every { appLifecycleSettingsStore.continueDubbingHintDismissed } returns MutableStateFlow(true)

        assertFalse(createViewModel().currentState.showContinueDubbingHint)
    }

    @Test
    fun `sections hint is shown until dismissed and dismissal is remembered`() {
        val vm = createViewModel()
        assertTrue(vm.currentState.showSectionsHint)

        vm.setEvent(Event.SectionsHintDismissed)
        sectionsHintDismissed.value = true

        assertFalse(vm.currentState.showSectionsHint)
        coVerify(exactly = 1) { appLifecycleSettingsStore.dismissDetailsSectionsHint() }
    }

    private companion object {
        const val ANIME_ID = 4
    }
}
