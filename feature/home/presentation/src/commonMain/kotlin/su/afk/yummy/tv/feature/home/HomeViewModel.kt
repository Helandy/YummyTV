package su.afk.yummy.tv.feature.home

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.contentLanguageChanges
import su.afk.yummy.tv.core.utils.system.BOOSTY_URL
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.model.HomeFeed
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.domain.home.model.hasPlayableTarget
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.GetHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.GetRecentlyAiredScheduleUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveLibraryNewEpisodeAnimeIdsUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveWatchedEpisodesUseCase
import su.afk.yummy.tv.domain.home.usecase.RefreshHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.RefreshRemoteContinueWatchingUseCase
import su.afk.yummy.tv.domain.watching.utils.formatWatchProgressClock
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkInputDestination
import su.afk.yummy.tv.feature.home.di.HomePreviewChannelBridge
import su.afk.yummy.tv.feature.home.handler.HomeAnnouncementHandler
import su.afk.yummy.tv.feature.home.handler.HomeContinueWatchingHandler
import su.afk.yummy.tv.feature.home.handler.HomeDialogsHandler
import su.afk.yummy.tv.feature.home.handler.HomePromptsHandler
import su.afk.yummy.tv.feature.home.handler.HomeRecommendationHandler
import su.afk.yummy.tv.feature.home.handler.HomeRecommendationVisibilityHandler
import su.afk.yummy.tv.feature.home.model.HomeFeedVisibilityParams
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_continue_watching_removed
import su.afk.yummy.tv.feature.home.resources.home_load_error
import su.afk.yummy.tv.feature.home.resources.home_next_episode_unavailable_toast
import su.afk.yummy.tv.feature.home.resources.home_refresh_error
import su.afk.yummy.tv.feature.home.resources.home_remote_continue_progress_toast
import su.afk.yummy.tv.feature.home.utils.enabledKinds
import su.afk.yummy.tv.feature.home.utils.toVisibleFeed
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val collectionNavigator: ICollectionNavigator,
    private val reviewsNavigator: IReviewsNavigator,
    private val scheduleNavigator: IScheduleNavigator,
    private val catalogSearchOpener: ICatalogSearchOpener,
    private val playerNavigator: IPlayerNavigator,
    private val getHomeFeed: GetHomeFeedUseCase,
    private val getCachedHomeFeed: GetCachedHomeFeedUseCase,
    private val refreshHomeFeed: RefreshHomeFeedUseCase,
    private val refreshRemoteContinueWatching: RefreshRemoteContinueWatchingUseCase,
    private val observeLibraryNewEpisodeAnimeIds: ObserveLibraryNewEpisodeAnimeIdsUseCase,
    private val observeWatchedEpisodes: ObserveWatchedEpisodesUseCase,
    private val getRecentlyAiredSchedule: GetRecentlyAiredScheduleUseCase,
    private val appClock: AppClock,
    private val settingsStore: YaniAccountSettingsStore,
    private val appearance: AppearanceSettingsStore,
    private val lifecycle: AppLifecycleSettingsStore,
    private val previewChannel: HomePreviewChannelBridge,
    private val analytics: HomeAnalytics,
    private val continueWatchingHandler: HomeContinueWatchingHandler,
    private val recommendationHandler: HomeRecommendationHandler,
    private val promptsHandler: HomePromptsHandler,
    private val announcementHandler: HomeAnnouncementHandler,
    private val connectivityMonitor: NetworkConnectivityMonitor,
) : BaseViewModel<HomeState.State, HomeState.Event, HomeState.Effect>() {

    /** Пустое состояние до первой загрузки: лента ещё не пришла, показывается лоадер. */
    override fun createInitialState() = HomeState.State()

    /** Лента без скрытых рекомендаций — из неё тайтл возвращается при откате. */
    private var rawFeed: HomeFeed? = null

    /** Зерно порядка «Аниме сезона»: новое на каждый заход, но стабильное, пока жива VM. */
    private val heroShuffleSeed = Random.nextLong()

    /** Всё, из чего к ленте добавляется секция новых серий. */
    private var feedParams = HomeFeedVisibilityParams()

    private var loadJob: Job? = null

    /**
     * Загрузки «Новых серий» идут по одной: при открытии главной их зовут init, первый кадр и
     * ON_RESUME разом. Следующая ждёт первую и берёт уже свежий кэш расписания, а не качает его заново.
     */
    private val recentlyAiredMutex = Mutex()

    /** «Продолжить просмотр» как пришло из источника, до скрытия ожидающих удаления. */
    private var rawContinueWatching: List<HomeContinueWatchingItem> = emptyList()

    /** Отложенные удаления из «Продолжить просмотр»: id тайтла → таймер окна отмены. */
    private val continueWatchingRemovalJobs = mutableMapOf<Int, Job>()

    private val dialogsHandler = HomeDialogsHandler(
        scope = viewModelScope,
        promptsHandler = promptsHandler,
        announcementHandler = announcementHandler,
        previewChannel = previewChannel,
        lifecycle = lifecycle,
        currentState = { currentState },
        updateState = ::setState,
    )

    private val recommendationVisibilityHandler = HomeRecommendationVisibilityHandler(
        scope = viewModelScope,
        settingsStore = settingsStore,
        recommendationHandler = recommendationHandler,
        analytics = analytics,
        currentState = { currentState },
        updateState = ::setState,
        emitEffect = ::setEffect,
        onVisibilityChanged = ::applyHiddenRecommendations,
    )

    init {
        analytics.eventScreenOpened()
        continueWatchingHandler.observe()
            .onEach { items ->
                rawContinueWatching = items
                setState {
                    copy(
                        continueWatching = visibleContinueWatching(pendingContinueWatchingRemovalIds),
                        isContinueWatchingLoaded = true,
                    )
                }
                dialogsHandler.updatePreviewChannelPrompt()
            }
            .launchIn(viewModelScope)
        observeLibraryAnimeIds()
        loadRecentlyAired()
        recommendationVisibilityHandler.observeHidden()
        dialogsHandler.observeAll()
        observeConnectivityRecovery()
        load()
        reloadOnContentLanguageChange()
    }

    /** Если первичная загрузка упала без сети (в т.ч. до выдачи прав на iOS), повторяем при появлении связи. */
    private fun observeConnectivityRecovery() {
        connectivityMonitor.isOffline
            .drop(1)
            .filter { offline -> !offline }
            .onEach {
                if (currentState.feed == null && currentState.error != null && loadJob?.isActive != true) {
                    load()
                    loadRecentlyAired()
                }
            }
            .launchIn(viewModelScope)
    }

    /** Лента кэшируется и запрашивается на языке контента, поэтому при его смене грузим её заново. */
    private fun reloadOnContentLanguageChange() {
        settingsStore.contentLanguageChanges()
            .onEach {
                setState { copy(feed = null, isLoading = true, error = null) }
                load()
            }
            .launchIn(viewModelScope)
    }

    /** Разбирает действия пользователя на главной: переходы, обновление, скрытие рекомендаций. */
    override fun onEvent(event: HomeState.Event) {
        when (event) {
            HomeState.Event.PostsSelected -> nav.navigate(PostsDestination)
            HomeState.Event.BloggersSelected -> nav.navigate(BloggerVideosDestination())
            HomeState.Event.SiteLinkSelected -> nav.navigate(DetailsSiteLinkInputDestination)
            is HomeState.Event.SimilarSearchSelected ->
                nav.replaceRoot(RootTab.CATALOG, CatalogDestination(initialQuery = event.value))

            is HomeState.Event.AnimeSelected -> {
                analytics.eventAnimeSelected(event.seriesId, event.animeName)
                nav.navigate(detailsNavigator.getDetailsDest(event.seriesId))
            }

            is HomeState.Event.CollectionSelected -> {
                analytics.eventCollectionSelected(event.collectionId)
                nav.navigate(collectionNavigator.getCollectionDest(event.collectionId))
            }

            is HomeState.Event.ContinueWatchingSelected -> {
                analytics.eventContinueWatchingSelected(event.entry)
                launchContinueWatching(event.entry)
            }

            HomeState.Event.RetrySelected -> {
                analytics.eventRetry()
                load()
            }

            HomeState.Event.ScreenResumed -> {
                val shouldRetryLoad = currentState.feed == null && currentState.error != null
                if (shouldRetryLoad && loadJob?.isActive != true && !connectivityMonitor.isOffline.value) {
                    load()
                }
                refreshRemoteContinueWatching()
                syncCachedContinueWatching()
                // На ТВ главная живёт в стеке и не пересоздаётся — без этого «Новые серии» не обновятся.
                loadRecentlyAired()
            }

            HomeState.Event.RefreshRequested -> refresh()

            HomeState.Event.CollectionsCatalogSelected -> {
                nav.navigate(collectionNavigator.getCollectionsCatalogDest())
            }

            HomeState.Event.RecommendationsCatalogSelected -> {
                nav.navigate(HomeRecommendationsDestination)
            }

            HomeState.Event.ScheduleSelected -> {
                nav.navigate(scheduleNavigator.getScheduleDest())
            }

            HomeState.Event.ReviewsSelected -> {
                nav.navigate(reviewsNavigator.feed())
            }

            HomeState.Event.SearchSelected -> catalogSearchOpener.openSearch()

            HomeState.Event.SupportPromptDismissed -> dialogsHandler.dismissSupportPrompt()
            HomeState.Event.CommunityPromptDismissed -> dialogsHandler.hideCommunityPrompt()
            HomeState.Event.CommunityPromptJoinClicked -> {
                dialogsHandler.hideCommunityPrompt()
                setEffect(HomeState.Effect.OpenUri(COMMUNITY_TELEGRAM_URL))
            }

            HomeState.Event.BoostyPromptDismissed -> dialogsHandler.hideBoostyPrompt()
            HomeState.Event.BoostyPromptSupportClicked -> {
                dialogsHandler.hideBoostyPrompt()
                setEffect(HomeState.Effect.OpenUri(BOOSTY_URL))
            }

            HomeState.Event.PreviewChannelPromptAccepted ->
                dialogsHandler.answerPreviewChannelPrompt(accepted = true)

            HomeState.Event.PreviewChannelPromptDismissed ->
                dialogsHandler.answerPreviewChannelPrompt(accepted = false)

            HomeState.Event.AnnouncementDismissed -> dialogsHandler.dismissAnnouncement()

            is HomeState.Event.RecommendationHideRequested ->
                recommendationVisibilityHandler.setHidden(event.animeId, hidden = true, ::findFeedAnimeTitle)

            is HomeState.Event.RecommendationRestoreRequested ->
                recommendationVisibilityHandler.setHidden(event.animeId, hidden = false, ::findFeedAnimeTitle)

            is HomeState.Event.ContinueWatchingRemoveRequested ->
                requestContinueWatchingRemoval(event.entry)

            is HomeState.Event.ContinueWatchingRemoveUndone ->
                undoContinueWatchingRemoval(event.animeId)
        }
    }

    private fun visibleContinueWatching(hiddenIds: Set<Int>) = rawContinueWatching.filterNot {
        it.animeId in hiddenIds
    }.toImmutableList()

    /**
     * Сразу прячет тайтл из «Продолжить просмотр», а насовсем убирает только по истечении окна
     * отмены: восстановить уже подавленную запись нечем.
     */
    private fun requestContinueWatchingRemoval(entry: HomeContinueWatchingItem) {
        val animeId = entry.animeId
        if (animeId in continueWatchingRemovalJobs) return
        setContinueWatchingRemovalPending(animeId, pending = true)
        continueWatchingRemovalJobs[animeId] = viewModelScope.launch {
            try {
                continueWatchingHandler.commitRemoval(animeId).onFailure { error ->
                    val message = errorHandler.parse(error, owner = "HomeViewModel").message
                    setEffect(HomeState.Effect.ShowToast(UiText.Plain(message)))
                }
            } finally {
                continueWatchingRemovalJobs.remove(animeId)
                setContinueWatchingRemovalPending(animeId, pending = false)
            }
        }
        setEffect(
            HomeState.Effect.ShowContinueWatchingUndo(
                message = UiText.ComposeRes(Res.string.home_continue_watching_removed),
                animeId = animeId,
            ),
        )
    }

    private fun undoContinueWatchingRemoval(animeId: Int) {
        continueWatchingRemovalJobs.remove(animeId)?.cancel() ?: return
        setContinueWatchingRemovalPending(animeId, pending = false)
    }

    private fun setContinueWatchingRemovalPending(
        animeId: Int,
        pending: Boolean,
    ) {
        setState {
            val ids = if (pending) {
                pendingContinueWatchingRemovalIds.adding(animeId)
            } else {
                pendingContinueWatchingRemovalIds.removing(animeId)
            }
            copy(
                pendingContinueWatchingRemovalIds = ids,
                continueWatching = visibleContinueWatching(ids),
            )
        }
    }

    /** Следит за списками пользователя — по ним отбираются тайтлы для блока новых серий. */
    private fun observeLibraryAnimeIds() {
        appearance.newEpisodesSources
            .flatMapLatest { sources -> observeLibraryNewEpisodeAnimeIds(sources) }
            .onEach { ids ->
                feedParams = feedParams.copy(libraryAnimeIds = ids)
                applyHiddenRecommendations()
            }
            .launchIn(viewModelScope)

        appearance.homeBlocks
            .onEach { blocks ->
                feedParams = feedParams.copy(
                    newEpisodesEnabled = blocks.any { it.kind == HomeBlockKind.MY_NEW_EPISODES && it.enabled },
                )
                setState { copy(blocks = blocks.enabledKinds()) }
                applyHiddenRecommendations()
            }
            .launchIn(viewModelScope)

        observeWatchedEpisodes()
            .onEach { watched ->
                feedParams = feedParams.copy(watchedEpisodes = watched)
                applyHiddenRecommendations()
            }
            .launchIn(viewModelScope)
    }

    /** Расписание кэшируется на час, поэтому лишней нагрузки на API это не даёт; ошибка не мешает главной. */
    private fun loadRecentlyAired() {
        viewModelScope.launch {
            recentlyAiredMutex.withLock {
                runSuspendCatching { getRecentlyAiredSchedule(appClock.nowMillis() / 1_000L) }
                    .onSuccess { items ->
                        feedParams = feedParams.copy(recentlyAired = items)
                        applyHiddenRecommendations()
                    }
            }
        }
    }

    private fun findFeedAnimeTitle(animeId: Int): String? = rawFeed?.sections?.asSequence()
        ?.flatMap { it.items.asSequence() }
        ?.firstOrNull { it.action == HomeFeedItemAction.OpenSeries(animeId) }
        ?.title

    /** Пересобирает видимую ленту из [rawFeed] с учётом скрытых рекомендаций. */
    private fun applyHiddenRecommendations() {
        val feed = rawFeed ?: return
        val hiddenIds = currentState.hiddenRecommendationIds
        setState {
            copy(feed = feed.toVisibleFeed(hiddenIds))
        }
    }

    /**
     * Открывает плеер по записи «продолжить просмотр», а без цели для запуска — детали тайтла.
     * Если предложенной следующей серии нет, сообщает об этом и тоже открывает детали.
     */
    private fun launchContinueWatching(entry: HomeContinueWatchingItem) {
        if (!entry.hasPlayableTarget()) {
            nav.navigate(detailsNavigator.getDetailsDest(entry.animeId))
            return
        }
        if (currentState.launchingContinueWatchingAnimeId != null) return
        setState { copy(launchingContinueWatchingAnimeId = entry.animeId) }
        viewModelScope.launch {
            try {
                val result = continueWatchingHandler.resolveLaunch(entry)
                if (result == null) {
                    setEffect(
                        HomeState.Effect.ShowToast(
                            UiText.ComposeRes(
                                Res.string.home_next_episode_unavailable_toast,
                                listOf(entry.episode),
                            ),
                        ),
                    )
                    nav.navigate(detailsNavigator.getDetailsDest(entry.animeId))
                    return@launch
                }
                result.remoteProgressSwitch?.let { progress ->
                    setEffect(
                        HomeState.Effect.ShowToast(
                            UiText.ComposeRes(
                                Res.string.home_remote_continue_progress_toast,
                                listOf(progress.episode, formatWatchProgressClock(progress.positionMs)),
                            ),
                        ),
                    )
                }
                nav.navigate(playerNavigator.getPlayerDest(result))
            } finally {
                setState { copy(launchingContinueWatchingAnimeId = null) }
            }
        }
    }

    /** Грузит ленту: сперва отдаёт кэш, чтобы не держать лоадер, затем обновляет из сети. */
    private fun load() {
        refreshRemoteContinueWatching()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val cachedFeed = if (currentState.feed == null) {
                runSuspendCatching { getCachedHomeFeed() }.getOrNull()
            } else {
                null
            }
            if (cachedFeed != null) {
                setState { copy(error = null) }
                applyFeed(cachedFeed, isLoading = false)
            } else if (currentState.feed == null) {
                setState { copy(isLoading = true, error = null) }
            } else {
                setState { copy(error = null) }
            }
            runSuspendCatching { getHomeFeed() }.fold(
                onSuccess = { feed -> applyFeed(feed, isLoading = false) },
                onFailure = { e ->
                    analytics.eventLoadError(e)
                    setState {
                        copy(
                            isLoading = false,
                            error = if (feed == null) {
                                UiText.Failure(e, UiText.ComposeRes(Res.string.home_load_error))
                            } else {
                                error
                            },
                        )
                    }
                },
            )
        }
    }

    /** Обновляет ленту по запросу пользователя, не стирая уже показанную при неудаче. */
    private fun refresh() {
        refreshRemoteContinueWatching()
        viewModelScope.launch {
            if (currentState.isLoading && currentState.feed == null) return@launch
            if (currentState.isRefreshing) return@launch
            val showInitialLoading = currentState.feed == null
            if (showInitialLoading) {
                setState { copy(isLoading = true, error = null) }
            } else {
                setState { copy(isRefreshing = true) }
            }
            loadRecentlyAired()
            val result = runSuspendCatching { refreshHomeFeed() }
            setState { copy(isRefreshing = false) }
            result.fold(
                onSuccess = { feed -> applyFeed(feed, isLoading = false) },
                onFailure = { e ->
                    analytics.eventLoadError(e)
                    if (!showInitialLoading) {
                        setEffect(
                            HomeState.Effect.ShowToast(UiText.ComposeRes(Res.string.home_refresh_error)),
                        )
                    }
                    if (currentState.feed == null) {
                        setState {
                            copy(
                                isLoading = false,
                                error = UiText.Failure(e, UiText.ComposeRes(Res.string.home_load_error)),
                            )
                        }
                    } else if (showInitialLoading) {
                        setState { copy(isLoading = false) }
                    }
                },
            )
        }
    }

    /** Подтягивает прогресс просмотра из кэша при возврате на экран: он мог измениться в плеере. */
    private fun syncCachedContinueWatching() {
        if (currentState.feed == null) return
        viewModelScope.launch {
            val cachedFeed = runSuspendCatching { getCachedHomeFeed() }.getOrNull() ?: return@launch
            val currentFeed = rawFeed
            applyFeed(
                feed = currentFeed?.copy(continueWatchingItems = cachedFeed.continueWatchingItems)
                    ?: cachedFeed,
                isLoading = false,
            )
        }
    }

    /** Запоминает исходную ленту и кладёт в состояние её видимую версию. */
    private fun applyFeed(
        feed: HomeFeed,
        isLoading: Boolean,
    ) {
        rawFeed = feed
        setState {
            copy(
                isLoading = isLoading,
                feed = feed.toVisibleFeed(hiddenRecommendationIds),
            )
        }
    }

    private fun HomeFeed.toVisibleFeed(hiddenIds: Set<Int>): HomeFeed =
        toVisibleFeed(hiddenIds, heroShuffleSeed, feedParams) {
            ""
        }
}
