package su.afk.yummy.tv.feature.details.details

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.catalog.usecase.GetRandomAnimeUseCase
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.details.handler.DetailsExtrasHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryMutationResult
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.DetailsScreenDataHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideoHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideosResult
import su.afk.yummy.tv.feature.details.details.handler.DetailsWatchTarget
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.details.model.DubbingOption
import su.afk.yummy.tv.feature.details.details.model.DubbingPickerState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.dubbings.sameEpisodeDubbing
import su.afk.yummy.tv.feature.details.episodes.dubbings.selectEpisodeDubbingLaunchVideo
import su.afk.yummy.tv.feature.details.mapper.episodeDubbingItems
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.screenshots.utils.screenshotGallery
import su.afk.yummy.tv.feature.details.utils.DETAILS_ONBOARDING_TOUR_ID
import su.afk.yummy.tv.feature.details.utils.animeSiteUrl
import su.afk.yummy.tv.feature.details.utils.fullscreenUrl
import su.afk.yummy.tv.feature.details.utils.playerPosterUrl
import su.afk.yummy.tv.feature.details.utils.withStars
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator

class DetailsViewModel internal constructor(
    private val animeId: Int,
    private val fromRandom: Boolean,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val commentsNavigator: ICommentsNavigator,
    private val reviewsNavigator: IReviewsNavigator,
    private val collectionNavigator: ICollectionNavigator,
    private val bloggerVideosNavigator: IBloggerVideosNavigator,
    private val catalogSearchOpener: ICatalogSearchOpener,
    private val imageViewNavigator: IImageViewNavigator,
    private val screenDataHandler: DetailsScreenDataHandler,
    private val libraryHandler: DetailsLibraryHandler,
    private val videoHandler: DetailsVideoHandler,
    private val subscriptionHandler: DetailsSubscriptionHandler,
    private val playerNavigationHandler: DetailsPlayback,
    private val sourceStars: SourceStarsHandler,
    private val extrasHandler: DetailsExtrasHandler,
    private val getRandomAnime: GetRandomAnimeUseCase,
    private val analytics: DetailsAnalytics,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
    private val episodePushSettingsStore: EpisodePushSettingsStore,
    private val progressDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : BaseViewModel<DetailsState.State, DetailsState.Event, DetailsState.Effect>() {

    fun interface Factory {
        fun create(animeId: Int, fromRandom: Boolean): DetailsViewModel
    }

    override fun createInitialState() = DetailsState.State(isRandomAnimeEnabled = fromRandom)

    private val anime4kDubbingState = screenDataHandler.anime4kDubbing(animeId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )
    private val yaniUserIdState = screenDataHandler.yaniUserId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = 0,
    )
    private var libraryMutationVersion = 0
    private var favoriteMutationVersion = 0

    /**
     * Значение избранного, выставленное пользователем, пока локальная библиотека его не подтвердила.
     * Пока оно задано, эмиссии библиотеки с прежним значением считаются устаревшими: иначе правило
     * `library.isFavorite || (isSignedIn && isFavorite)` возвращает `true`, и снять его уже нельзя.
     */
    private var pendingFavorite: Boolean? = null
    private var trailersRequested = false
    private var ratingOverviewRequested = false
    private var collectionsRequested = false
    private var loadJob: Job? = null
    private var localWatchProgress: List<AnimeWatchProgress> = emptyList()
    private var starredDubbings: Set<String> = emptySet()
    private var starredBalancers: Set<String> = emptySet()

    init {
        analytics.eventDetailsScreenOpened(animeId, animeName = currentState.details?.title)
        load()
        observeSourceStars()
        appLifecycleSettingsStore.notificationPermissionRequested
            .onEach { requested -> setState { copy(notificationPermissionRequested = requested) } }
            .launchIn(viewModelScope)
        combine(
            appLifecycleSettingsStore.episodePushPromptShown,
            episodePushSettingsStore.enabled,
        ) { shown, enabled -> !shown && enabled }
            .onEach { available -> setState { copy(episodePushPromptAvailable = available) } }
            .launchIn(viewModelScope)
        appLifecycleSettingsStore.continueDubbingHintDismissed
            .onEach { dismissed -> setState { copy(showContinueDubbingHint = !dismissed) } }
            .launchIn(viewModelScope)
        appLifecycleSettingsStore.detailsSectionsHintDismissed
            .onEach { dismissed -> setState { copy(showSectionsHint = !dismissed) } }
            .launchIn(viewModelScope)
        screenDataHandler.detailsSections
            .onEach { sections -> setState { copy(sections = sections.toImmutableList()) } }
            .launchIn(viewModelScope)
        screenDataHandler.minimalDetails
            .onEach { minimal -> setState { copy(minimalDetails = minimal) } }
            .launchIn(viewModelScope)
        appLifecycleSettingsStore.onboardingToursSeen
            .map { tours -> DETAILS_ONBOARDING_TOUR_ID !in tours }
            .onEach { pending -> setState { copy(onboardingTourPending = pending) } }
            .launchIn(viewModelScope)
        screenDataHandler.observeLibraryState(animeId)
            .onEach { library ->
                val pending = pendingFavorite
                val staleFavorite = pending != null && library.isFavorite != pending
                if (pending != null && !staleFavorite) pendingFavorite = null
                setState {
                    copy(
                        isInLibrary = library.isInLibrary || (isSignedIn && libraryList != null),
                        isFavorite = if (staleFavorite) {
                            isFavorite
                        } else {
                            library.isFavorite || (isSignedIn && isFavorite)
                        },
                    )
                }
            }
            .launchIn(viewModelScope)
        screenDataHandler.observeUserRating(animeId)
            .onEach { rating -> setState { copy(userRating = rating) } }
            .launchIn(viewModelScope)
        // Оценку меняют на экране рейтинга — по возврату голоса в карточке должны совпасть.
        screenDataHandler.observeUserRating(animeId)
            .distinctUntilChanged()
            .drop(1)
            .onEach { refreshRatingOverview() }
            .launchIn(viewModelScope)
        screenDataHandler.observeWatchProgress(animeId)
            .flowOn(progressDispatcher)
            .onEach { progress ->
                localWatchProgress = progress
                updateMergedWatchProgress()
            }
            .launchIn(viewModelScope)
        var sessionSeen = false
        screenDataHandler.observeAccountSession()
            .onEach { session ->
                val wasSignedIn = currentState.isSignedIn
                // Первая эмиссия — лишь стартовое состояние: загрузка видео сама учитывает вход
                // (кэш → рефреш для залогиненного, иначе обычная загрузка). Рефреш здесь был бы дублем.
                val firstEmission = !sessionSeen
                sessionSeen = true
                val signedIn = session.isAuthorized
                setState {
                    copy(
                        isSignedIn = signedIn,
                        subscriptions = if (!signedIn) persistentListOf() else subscriptions,
                        showSubscriptionsPicker = signedIn && showSubscriptionsPicker,
                        isSubscriptionsLoading = signedIn && isSubscriptionsLoading,
                    )
                }
                if (signedIn && !wasSignedIn) {
                    viewModelScope.launch {
                        refreshLibraryState()
                        if (!firstEmission && !currentState.isProgressRefreshing) refreshVideosFromNetwork()
                    }
                } else if (!signedIn) {
                    setState { copy(libraryList = null) }
                    updateMergedWatchProgress(serverVideos = emptyList())
                }
            }
            .launchIn(viewModelScope)
    }

    /** Сбой кубика уходит на экран ошибки; «Повторить» оттуда тянет следующий случайный тайтл. */
    private var randomAnimeFailed = false

    override fun onRetry() {
        if (randomAnimeFailed) openRandomAnime()
    }

    /** Заменяет текущую деталку новой случайной, оставляя в стеке то, что было под ней (каталог). */
    private fun openRandomAnime() {
        if (currentState.isRandomAnimeLoading) return
        viewModelScope.launch {
            setState { copy(isRandomAnimeLoading = true) }
            try {
                val anime = getRandomAnime() ?: error("Random anime response is empty")
                randomAnimeFailed = false
                nav.replace(detailsNavigator.getRandomDetailsDest(anime.id))
            } catch (error: Throwable) {
                currentCoroutineContext().ensureActive()
                randomAnimeFailed = true
                throw error
            } finally {
                setState { copy(isRandomAnimeLoading = false) }
            }
        }
    }

    override fun onEvent(event: DetailsState.Event) {
        when (event) {
            DetailsState.Event.RefreshSelected -> refresh()
            DetailsState.Event.BackSelected -> nav.back()
            DetailsState.Event.ShareSelected -> shareAnime()
            DetailsState.Event.NewSearchSelected -> catalogSearchOpener.openSearch()
            DetailsState.Event.RandomAnimeSelected -> openRandomAnime()
            DetailsState.Event.RetrySelected -> {
                analytics.eventDetailsRetry(animeId, animeName = currentState.details?.title)
                load()
            }

            is DetailsState.Event.WatchLongClicked -> {
                val videos = (currentState.videosState as? VideosUiState.Content)?.videos
                videos?.firstOrNull { it.episode == event.episode }?.let {
                    showDubbingPicker(it, openedByLongPress = true)
                }
            }

            DetailsState.Event.WatchSelected -> {
                analytics.eventDetailsWatchSelected(animeId, animeName = currentState.details?.title)
                onWatchSelected()
            }

            is DetailsState.Event.AnimeSelected -> {
                val details = currentState.details
                analytics.eventDetailsAnimeSelected(
                    animeId = animeId,
                    targetAnimeId = event.seriesId,
                    animeName = details?.title,
                    targetAnimeName = details?.viewingOrder?.firstOrNull { it.animeId == event.seriesId }?.title,
                )
                nav.navigate(detailsNavigator.getDetailsDest(event.seriesId))
            }

            is DetailsState.Event.BalancerConfirmed -> {
                analytics.eventDetailsBalancerConfirmed(animeId, event.video, animeName = currentState.details?.title)
                setState { copy(pendingBalancerSelection = null) }
                navigateToPlayer(event.video)
            }

            DetailsState.Event.BalancerPickerDismissed -> setState { copy(pendingBalancerSelection = null) }

            is DetailsState.Event.DubbingSelected -> {
                setState { copy(pendingDubbingSelection = null) }
                val allVideos =
                    (currentState.videosState as? VideosUiState.Content)?.videos.orEmpty()
                showBalancerPicker(
                    video = event.video,
                    candidateVideos = allVideos.sameEpisodeDubbing(event.video),
                )
            }

            DetailsState.Event.DubbingPickerDismissed -> setState { copy(pendingDubbingSelection = null) }

            is DetailsState.Event.DubbingStarToggled ->
                viewModelScope.launch { sourceStars.toggleDubbing(event.name) }

            is DetailsState.Event.BalancerStarToggled ->
                viewModelScope.launch { sourceStars.toggleBalancer(event.playerName) }

            DetailsState.Event.FullDetailsSelected ->
                nav.navigate(detailsNavigator.getFullDetailsDest(animeId))

            DetailsState.Event.InfoSelected -> setState { copy(showInfoSheet = true) }

            DetailsState.Event.InfoDismissed -> setState { copy(showInfoSheet = false) }

            is DetailsState.Event.GenreSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, event.id))

            is DetailsState.Event.StudioSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, event.id, event.url))

            is DetailsState.Event.DirectorSelected ->
                nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, event.id))

            DetailsState.Event.EpisodesSelected ->
                nav.navigate(detailsNavigator.getEpisodesDest(animeId))

            is DetailsState.Event.EpisodeDubbingsSelected ->
                nav.navigate(detailsNavigator.getEpisodeDubbingsDest(animeId, event.episode))

            DetailsState.Event.TrailersSelected ->
                nav.navigate(detailsNavigator.getTrailersDest(animeId))

            DetailsState.Event.SimilarSelected ->
                nav.navigate(detailsNavigator.getSimilarDest(animeId))

            DetailsState.Event.ViewingOrderSelected ->
                nav.navigate(detailsNavigator.getViewingOrderDest(animeId))

            DetailsState.Event.ScreenshotsSelected ->
                nav.navigate(detailsNavigator.getScreenshotsDest(animeId))

            is DetailsState.Event.ScreenshotSelected -> {
                analytics.eventScreenshotsScreenshotSelected(animeId, event.index, animeName = currentState.details?.title)
                openScreenshot(event.index)
            }

            DetailsState.Event.RatingScreenSelected ->
                nav.navigate(detailsNavigator.getRatingDest(animeId))

            is DetailsState.Event.CollectionSelected ->
                nav.navigate(collectionNavigator.getCollectionDest(event.collectionId))

            DetailsState.Event.CollectionsSelected ->
                nav.navigate(detailsNavigator.getCollectionsDest(animeId))

            DetailsState.Event.CommentsSelected -> {
                analytics.eventDetailsCommentsSelected(animeId, animeName = currentState.details?.title)
                nav.navigate(commentsNavigator.getAnimeCommentsDest(animeId, currentState.details?.commentsCount))
            }

            DetailsState.Event.ReviewsSelected -> nav.navigate(reviewsNavigator.list(animeId))
            DetailsState.Event.BloggerVideosSelected -> nav.navigate(bloggerVideosNavigator.anime(animeId))

            DetailsState.Event.LibraryToggled ->
                viewModelScope.launch { toggleLibrary() }

            DetailsState.Event.FavoriteToggled ->
                viewModelScope.launch { toggleFavorite() }

            DetailsState.Event.LibraryListPickerDismissed -> setState { copy(showLibraryListPicker = false) }
            is DetailsState.Event.LibraryListSelected -> {
                analytics.eventDetailsLibraryListSelected(animeId, event.list, animeName = currentState.details?.title)
                viewModelScope.launch { addToLibrary(event.list) }
            }

            DetailsState.Event.PosterClicked -> {
                analytics.eventDetailsPosterClicked(animeId, animeName = currentState.details?.title)
                currentState.details?.poster?.fullscreenUrl()?.let { url ->
                    nav.navigate(imageViewNavigator(imageUrl = url))
                }
            }

            DetailsState.Event.SubscriptionsRouteSelected -> {
                analytics.eventDetailsSubscriptionsMobileSelected(animeId, animeName = currentState.details?.title)
                nav.navigate(detailsNavigator.getSubscriptionsDest(animeId))
            }

            DetailsState.Event.SubscriptionsSelected -> {
                analytics.eventDetailsSubscriptionsTvSelected(animeId, animeName = currentState.details?.title)
                setState { copy(showSubscriptionsPicker = true) }
                loadSubscriptionsForPicker()
            }

            DetailsState.Event.SubscriptionsDismissed -> setState { copy(showSubscriptionsPicker = false) }
            is DetailsState.Event.SubscriptionToggled -> toggleSubscription(event.key)
            DetailsState.Event.SubscriptionsSignInPromptSelected ->
                setState { copy(showSubscriptionsSignInPrompt = true) }

            DetailsState.Event.SubscriptionsSignInPromptDismissed ->
                setState { copy(showSubscriptionsSignInPrompt = false) }

            DetailsState.Event.SignInSelected -> {
                setState { copy(showSubscriptionsSignInPrompt = false) }
                nav.switchRoot(RootTab.ACCOUNT)
            }

            DetailsState.Event.NotificationPermissionRequested -> viewModelScope.launch {
                appLifecycleSettingsStore.markNotificationPermissionRequested()
            }

            DetailsState.Event.EpisodePushPromptShown -> viewModelScope.launch {
                appLifecycleSettingsStore.markEpisodePushPromptShown()
            }

            DetailsState.Event.SectionsHintDismissed -> viewModelScope.launch {
                appLifecycleSettingsStore.dismissDetailsSectionsHint()
            }

            DetailsState.Event.TrailersSectionVisible -> onTrailersSectionVisible()
            DetailsState.Event.RatingSectionVisible -> onRatingSectionVisible()
            DetailsState.Event.CollectionsSectionVisible -> onCollectionsSectionVisible()

            DetailsState.Event.OnboardingTourFinished -> viewModelScope.launch {
                appLifecycleSettingsStore.markOnboardingTourSeen(DETAILS_ONBOARDING_TOUR_ID)
            }
        }
    }

    private suspend fun toggleLibrary() {
        val details = currentState.details ?: return
        if (currentState.isInLibrary) {
            val previousList = currentState.libraryList
            val wasInLibrary = currentState.isInLibrary
            val wasFavorite = currentState.isFavorite
            val wasSignedIn = currentState.isSignedIn
            libraryMutationVersion++
            setState { copy(isInLibrary = false, libraryList = null) }
            when (
                val result = libraryHandler.removeFromLibrary(
                    animeId = animeId,
                    details = details,
                    previousList = previousList,
                    wasInLibrary = wasInLibrary,
                    isFavorite = wasFavorite,
                    isSignedIn = wasSignedIn,
                )
            ) {
                DetailsLibraryMutationResult.Success -> Unit
                is DetailsLibraryMutationResult.RollbackFavorite -> Unit
                is DetailsLibraryMutationResult.RollbackLibrary -> setState {
                    copy(isInLibrary = result.isInLibrary, libraryList = result.libraryList)
                }
            }
        } else {
            setState { copy(showLibraryListPicker = true) }
        }
    }

    private suspend fun addToLibrary(list: UserAnimeList) {
        val details = currentState.details ?: return
        val wasInLibrary = currentState.isInLibrary
        val previousList = currentState.libraryList
        val wasFavorite = currentState.isFavorite
        val wasSignedIn = currentState.isSignedIn
        libraryMutationVersion++
        setState { copy(showLibraryListPicker = false, isInLibrary = true, libraryList = list) }
        when (
            val result = libraryHandler.addToLibrary(
                animeId = animeId,
                details = details,
                list = list,
                wasInLibrary = wasInLibrary,
                previousList = previousList,
                isFavorite = wasFavorite,
                isSignedIn = wasSignedIn,
            )
        ) {
            DetailsLibraryMutationResult.Success -> Unit
            is DetailsLibraryMutationResult.RollbackFavorite -> Unit
            is DetailsLibraryMutationResult.RollbackLibrary -> {
                setState {
                    copy(
                        isInLibrary = result.isInLibrary,
                        libraryList = result.libraryList,
                    )
                }
            }
        }
    }

    private suspend fun toggleFavorite() {
        val details = currentState.details ?: return
        val wasFavorite = currentState.isFavorite
        val nextFavorite = !wasFavorite
        val wasSignedIn = currentState.isSignedIn
        favoriteMutationVersion++
        pendingFavorite = nextFavorite
        setState { copy(isFavorite = nextFavorite) }
        when (
            val result = libraryHandler.setFavorite(
                animeId = animeId,
                details = details,
                favorite = nextFavorite,
                previousFavorite = wasFavorite,
                isSignedIn = wasSignedIn,
            )
        ) {
            DetailsLibraryMutationResult.Success -> Unit
            is DetailsLibraryMutationResult.RollbackLibrary -> Unit
            is DetailsLibraryMutationResult.RollbackFavorite -> {
                pendingFavorite = null
                setState { copy(isFavorite = result.isFavorite) }
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        trailersRequested = false
        ratingOverviewRequested = false
        collectionsRequested = false
        setState {
            copy(
                isTrailersLoading = false,
                isRatingOverviewLoading = false,
                isRatingOverviewLoaded = false,
            )
        }
        loadJob = viewModelScope.launch {
            supervisorScope {
                launch { loadDetails() }
                launch { loadEpisodeFrames() }
                launch { refreshLibraryState() }
                launch { loadVideosIfCacheMissing() }
            }
        }
    }

    private fun refresh() {
        if (currentState.isRefreshing || currentState.details == null) return
        setState { copy(isRefreshing = true) }
        val previousLoad = loadJob
        val shouldRefreshTrailers = trailersRequested && DetailsSectionKind.VIDEO in currentState.sections
        val shouldRefreshRating = ratingOverviewRequested && DetailsSectionKind.RATING in currentState.sections
        val shouldRefreshCollections = collectionsRequested && DetailsSectionKind.COLLECTIONS in currentState.sections
        loadJob = viewModelScope.launch {
            try {
                previousLoad?.cancelAndJoin()
                setState { copy(isTrailersLoading = false, isRatingOverviewLoading = false) }
                supervisorScope {
                    launch {
                        loadDetails(forceRefresh = true)
                        launch {
                            extrasHandler.refreshEpisodeFrames(animeId)
                                .onSuccess { frames -> setState { copy(episodeFrames = frames) } }
                        }
                        if (shouldRefreshTrailers) {
                            extrasHandler.refreshTrailers(animeId, currentState.details?.trailersCount)
                                .onSuccess { trailers -> setState { copy(trailers = trailers.toImmutableList()) } }
                        }
                    }
                    if (shouldRefreshRating) {
                        launch {
                            extrasHandler.refreshRatingOverview(animeId)
                                .onSuccess { overview ->
                                    setState { copy(ratingOverview = overview, isRatingOverviewLoaded = true) }
                                }
                        }
                    }
                    if (shouldRefreshCollections) {
                        launch {
                            extrasHandler.refreshCollections(animeId).onSuccess { collections ->
                                setState { copy(collectionsBadge = collections.badge, collections = collections.items.toImmutableList()) }
                            }
                        }
                    }
                    launch { refreshLibraryState(forceRefresh = true) }
                    launch { refreshVideosFromNetwork() }
                }
            } finally {
                setState { copy(isRefreshing = false) }
            }
        }
    }

    private fun onTrailersSectionVisible() {
        if (trailersRequested) return
        if (DetailsSectionKind.VIDEO !in currentState.sections) return
        trailersRequested = true
        if (currentState.details?.trailersCount == 0) return
        viewModelScope.launch { loadTrailers() }
    }

    private fun onRatingSectionVisible() {
        if (ratingOverviewRequested) return
        if (DetailsSectionKind.RATING !in currentState.sections) return
        ratingOverviewRequested = true
        viewModelScope.launch { loadRatingOverview() }
    }

    private fun onCollectionsSectionVisible() {
        if (collectionsRequested) return
        if (DetailsSectionKind.COLLECTIONS !in currentState.sections) return
        collectionsRequested = true
        viewModelScope.launch { loadCollections() }
    }

    private suspend fun loadTrailers() {
        setState { copy(isTrailersLoading = true) }
        try {
            val trailers = extrasHandler.loadTrailers(animeId, trailersCount = currentState.details?.trailersCount)
            setState { copy(trailers = trailers.toImmutableList()) }
        } finally {
            setState { copy(isTrailersLoading = false) }
        }
    }

    private suspend fun loadRatingOverview() {
        setState { copy(isRatingOverviewLoading = true) }
        try {
            val overview = extrasHandler.loadRatingOverview(animeId)
            setState { copy(ratingOverview = overview, isRatingOverviewLoaded = true) }
        } finally {
            setState { copy(isRatingOverviewLoading = false) }
        }
    }

    private suspend fun loadCollections() {
        val collections = extrasHandler.loadCollections(animeId)
        setState {
            copy(
                collectionsBadge = collections.badge,
                collections = collections.items.toImmutableList(),
            )
        }
    }

    private suspend fun loadEpisodeFrames() {
        val frames = extrasHandler.loadEpisodeFrames(animeId)
        setState { copy(episodeFrames = frames) }
    }

    private fun refreshRatingOverview() {
        if (!ratingOverviewRequested) return
        viewModelScope.launch {
            val overview = extrasHandler.loadRatingOverview(animeId)
            overview?.let { setState { copy(ratingOverview = it, isRatingOverviewLoaded = true) } }
        }
    }

    /** Галерея всех скриншотов, начиная с выбранного. */
    private fun openScreenshot(index: Int) {
        val gallery = currentState.screenshots.screenshotGallery(index) ?: return
        nav.navigate(
            imageViewNavigator.galleryWithFallbacks(
                imageUrls = gallery.urls,
                selectedIndex = gallery.selectedIndex,
                fallbackUrls = gallery.fallbacks,
            ),
        )
    }

    private suspend fun refreshLibraryState(forceRefresh: Boolean = false) {
        if (!currentState.isSignedIn) return
        val libraryVersion = libraryMutationVersion
        val favoriteVersion = favoriteMutationVersion
        libraryHandler.refreshAuthorizedState(animeId, forceRefresh)
            .onSuccess { refreshed ->
                setState {
                    var next = this
                    if (libraryVersion == libraryMutationVersion) {
                        next = next.copy(
                            isInLibrary = isInLibrary || (refreshed?.isInLibrary == true),
                            libraryList = refreshed?.libraryList,
                        )
                    }
                    if (favoriteVersion == favoriteMutationVersion) {
                        next = next.copy(isFavorite = isFavorite || (refreshed?.isFavorite == true))
                    }
                    next
                }
            }
    }

    private suspend fun loadDetails(forceRefresh: Boolean = false) {
        setState { copy(isLoading = true, error = null) }
        screenDataHandler.loadDetails(animeId, forceRefresh).fold(
            onSuccess = { details ->
                setState { copy(isLoading = false, details = details) }
                screenDataHandler.refreshLibraryMetadata(
                    animeId = details.id,
                    title = details.title,
                    poster = details.poster,
                    year = details.year,
                )
            },
            onFailure = { e ->
                analytics.eventDetailsLoadError(e)
                setState {
                    copy(
                        isLoading = false,
                        error = UiText.Failure(e, UiText.ComposeRes(Res.string.details_load_error)),
                    )
                }
            },
        )
    }

    private suspend fun loadVideos(loadSubscriptionsAfter: Boolean = false) {
        setState { copy(videosState = VideosUiState.Loading) }
        videoHandler.load(
            animeId = animeId,
            pendingSubscriptionStates = subscriptionHandler.pendingSubscriptionStates(animeId),
        ).fold(
            onSuccess = { result ->
                setVideos(result)
                if (loadSubscriptionsAfter || (currentState.showSubscriptionsPicker && currentState.isSubscriptionsLoading)) {
                    loadSubscriptions()
                }
                if (currentState.isWatchLaunchPending) {
                    openInitialVideo(result.videos)
                }
            },
            onFailure = {
                setState {
                    copy(
                        videosState = VideosUiState.Error(UiText.Failure(it)),
                        watchProgress = DetailsWatchProgressIndex.Empty,
                        isWatchLaunchPending = false,
                        isSubscriptionsLoading = false,
                    )
                }
            },
        )
    }

    private suspend fun loadVideosIfCacheMissing() {
        val cached = videoHandler.loadCached(
            animeId = animeId,
            pendingSubscriptionStates = subscriptionHandler.pendingSubscriptionStates(animeId),
        )
        if (cached != null) {
            // isSignedIn в состоянии приходит асинхронно — берём сессию напрямую и поднимаем флаг
            // до показа кэша, иначе кнопка успевает мигнуть доступной.
            val signedIn = screenDataHandler.observeAccountSession().first().isAuthorized
            if (signedIn) setState { copy(isProgressRefreshing = true) }
            setVideos(cached)
            if (signedIn) {
                // Кэш читается без учёта возраста: свежий (до 5 минут) остаётся как есть, просроченный
                // обновится из сети. Принудительный рефреш при каждом открытии не нужен.
                refreshVideosFromNetwork(force = false)
            }
            return
        }
        loadVideos()
    }

    private fun setVideos(result: DetailsVideosResult) {
        setState {
            copy(
                videosState = result.videosState,
                subscriptions = result.subscriptions.toImmutableList(),
                watchProgress = buildWatchProgressIndex(result.videos),
            )
        }
    }

    /** [force] = false: кэш видео моложе TTL берётся как есть, в сеть идёт только просроченный. */
    private suspend fun refreshVideosFromNetwork(force: Boolean = true) {
        setState { copy(isProgressRefreshing = true) }
        try {
            val pending = subscriptionHandler.pendingSubscriptionStates(animeId)
            val loaded = if (force) {
                videoHandler.refresh(animeId = animeId, pendingSubscriptionStates = pending)
            } else {
                videoHandler.load(animeId = animeId, pendingSubscriptionStates = pending)
            }
            loaded.onSuccess { result ->
                setVideos(result)
                if (currentState.isWatchLaunchPending) {
                    openInitialVideo(result.videos)
                }
            }.onFailure { error ->
                if (currentState.videosState !is VideosUiState.Content) {
                    setState { copy(videosState = VideosUiState.Error(UiText.Failure(error)), isWatchLaunchPending = false) }
                }
            }
        } finally {
            setState { copy(isProgressRefreshing = false) }
        }
    }

    private fun updateMergedWatchProgress(
        serverVideos: List<AnimeVideo> = (currentState.videosState as? VideosUiState.Content)?.videos.orEmpty(),
    ) {
        setState {
            copy(watchProgress = buildWatchProgressIndex(serverVideos))
        }
    }

    private fun buildWatchProgressIndex(videos: List<AnimeVideo>): DetailsWatchProgressIndex =
        DetailsWatchProgressIndex.merge(
            animeId = animeId,
            localEntries = localWatchProgress,
            videos = videos,
        )

    private fun shareAnime() {
        val details = currentState.details ?: return
        val url = animeSiteUrl(details.animeUrl) ?: return
        setEffect(DetailsState.Effect.ShareAnime(title = details.title, url = url))
    }

    private fun onWatchSelected() {
        if (currentState.isProgressRefreshing) return
        when (val videosState = currentState.videosState) {
            is VideosUiState.Content -> openInitialVideo(videosState.videos)
            VideosUiState.NotLoaded,
            VideosUiState.Empty,
            is VideosUiState.Error,
                -> {
                setState { copy(isWatchLaunchPending = true) }
                viewModelScope.launch { loadVideos() }
            }

            VideosUiState.Loading -> setState { copy(isWatchLaunchPending = true) }
        }
    }

    private fun loadSubscriptionsForPicker() {
        if (!currentState.isSignedIn || currentState.isSubscriptionsLoading) {
            return
        }
        when (currentState.videosState) {
            is VideosUiState.Content -> viewModelScope.launch { loadSubscriptions() }
            VideosUiState.NotLoaded,
            VideosUiState.Empty,
            is VideosUiState.Error,
                -> viewModelScope.launch { loadVideos(loadSubscriptionsAfter = true) }

            VideosUiState.Loading -> setState { copy(isSubscriptionsLoading = true) }
        }
    }

    private fun openInitialVideo(videos: List<AnimeVideo>) {
        when (
            val target = videoHandler.resolveWatchTarget(
                animeId = animeId,
                videos = videos,
                watchProgress = currentState.watchProgress,
            )
        ) {
            is DetailsWatchTarget.Continue -> {
                setState { copy(isWatchLaunchPending = false) }
                resumePlayback(target.video)
            }

            is DetailsWatchTarget.Initial -> {
                setState { copy(isWatchLaunchPending = false) }
                showDubbingPicker(target.video)
            }

            null -> setState { copy(isWatchLaunchPending = false) }
        }
    }

    private suspend fun loadSubscriptions() {
        if (!currentState.isSignedIn) {
            setState { copy(isSubscriptionsLoading = false, subscriptions = persistentListOf()) }
            return
        }
        setState { copy(isSubscriptionsLoading = true) }
        subscriptionHandler.reloadSubscriptions(animeId).fold(
            onSuccess = { subscriptions ->
                setState {
                    copy(
                        isSubscriptionsLoading = false,
                        subscriptions = subscriptions.toImmutableList(),
                    )
                }
            },
            onFailure = { setState { copy(isSubscriptionsLoading = false) } },
        )
    }

    private fun toggleSubscription(key: String) {
        if (!currentState.isSignedIn) return
        val option = currentState.subscriptions.firstOrNull { it.key == key } ?: return
        val wasSubscribed = option.isSubscribed
        analytics.eventDetailsSubscriptionTvToggled(
            animeId = animeId,
            animeName = currentState.details?.title,
            videoId = option.subscriptionVideoId,
            targetState = !wasSubscribed,
        )
        setSubscriptionState(key, !wasSubscribed)
        viewModelScope.launch {
            val changed = subscriptionHandler.commitSubscriptionChange(
                animeId = animeId,
                option = option,
                subscribed = !wasSubscribed,
            )
            if (!changed) {
                setSubscriptionState(key, wasSubscribed)
                return@launch
            }
            subscriptionHandler.reloadSubscriptions(animeId).onSuccess { subscriptions ->
                setState { copy(subscriptions = subscriptions.toImmutableList()) }
            }
        }
    }

    private fun setSubscriptionState(key: String, subscribed: Boolean) {
        setState {
            copy(
                subscriptions = subscriptions.map {
                    if (it.key == key) it.copy(isSubscribed = subscribed) else it
                }.toImmutableList(),
            )
        }
    }

    private fun observeSourceStars() {
        viewModelScope.launch {
            sourceStars.starredDubbings.collect { starred ->
                starredDubbings = starred
                setState { copy(pendingDubbingSelection = pendingDubbingSelection?.withStars(starred)) }
            }
        }
        viewModelScope.launch {
            sourceStars.starredBalancers.collect { starred ->
                starredBalancers = starred
                setState { copy(pendingBalancerSelection = pendingBalancerSelection?.withStars(starred)) }
            }
        }
    }

    private fun showDubbingPicker(video: AnimeVideo, openedByLongPress: Boolean = false) {
        val allVideos = (currentState.videosState as? VideosUiState.Content)?.videos ?: return
        val episode = video.episode
        val options = allVideos.episodeDubbingItems(episode).mapNotNull { item ->
            allVideos.selectEpisodeDubbingLaunchVideo(
                episode = episode,
                dubbingName = item.name,
            )?.let { DubbingOption(video = it, item = item) }
        }
        if (options.isEmpty()) {
            showBalancerPicker(video)
            return
        }
        setState {
            copy(
                showContinueDubbingHint = showContinueDubbingHint && !openedByLongPress,
                pendingDubbingSelection = DubbingPickerState(
                    openedByLongPress = openedByLongPress,
                    episode = episode,
                    options = options.toImmutableList(),
                ).withStars(starredDubbings),
            )
        }
        if (openedByLongPress) {
            viewModelScope.launch { appLifecycleSettingsStore.dismissContinueDubbingHint() }
        }
    }

    private fun showBalancerPicker(video: AnimeVideo, candidateVideos: List<AnimeVideo>? = null) {
        val allVideos = candidateVideos
            ?: (currentState.videosState as? VideosUiState.Content)?.videos
            ?: return
        when (
            val selection = playerNavigationHandler.selectPlayer(
                video = video,
                allVideos = allVideos,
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

    private fun reportUnsupportedPlayers(picker: BalancerPickerState) {
        picker.options
            .filter { !it.isSupported }
            .forEach { option ->
                analytics.eventDetailsUnsupportedPlayerShown(
                    animeId = animeId,
                    animeName = currentState.details?.title,
                    episode = picker.episodeNumber,
                    playerName = option.playerName,
                )
            }
    }

    private fun navigateToPlayer(video: AnimeVideo) {
        viewModelScope.launch {
            if (!playerNavigationHandler.confirmOpen(video)) return@launch
            val details = currentState.details
            playerNavigationHandler.prepareNavigation(
                video = video,
                animeTitle = details?.title ?: "",
                animeId = animeId,
                posterUrl = details.playerPosterUrl(),
                resumeFromMs = currentState.watchProgress.resumeFromMsFor(video),
            ).invoke()
        }
    }

    private fun resumePlayback(video: AnimeVideo) {
        val details = currentState.details
        playerNavigationHandler.prepareNavigation(
            video = video,
            animeTitle = details?.title ?: "",
            animeId = animeId,
            posterUrl = details.playerPosterUrl(),
            resumeFromMs = currentState.watchProgress.resumeFromMsFor(video),
            ).invoke()
    }
}
