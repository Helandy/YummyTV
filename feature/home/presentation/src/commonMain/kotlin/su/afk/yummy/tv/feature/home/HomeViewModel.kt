package su.afk.yummy.tv.feature.home

import kotlin.random.Random
import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.model.watching.ContinueWatchingLaunch
import su.afk.yummy.tv.core.model.watching.ContinueWatchingRemoteProgressSwitch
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
import su.afk.yummy.tv.feature.home.handler.HomePromptsHandler
import su.afk.yummy.tv.feature.home.handler.HomeRecommendationHandler
import su.afk.yummy.tv.feature.home.model.HomeAnnouncementResult
import su.afk.yummy.tv.feature.home.model.HomeFeedVisibilityParams
import su.afk.yummy.tv.feature.home.model.PromptSchedule
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_continue_watching_removed
import su.afk.yummy.tv.feature.home.resources.home_load_error
import su.afk.yummy.tv.feature.home.resources.home_next_episode_unavailable_toast
import su.afk.yummy.tv.feature.home.resources.home_recommendation_auth_required
import su.afk.yummy.tv.feature.home.resources.home_recommendation_error
import su.afk.yummy.tv.feature.home.resources.home_recommendation_hidden
import su.afk.yummy.tv.feature.home.resources.home_refresh_error
import su.afk.yummy.tv.feature.home.resources.home_remote_continue_progress_toast
import su.afk.yummy.tv.feature.home.utils.enabledKinds
import su.afk.yummy.tv.feature.home.utils.shouldOfferPreviewChannel
import su.afk.yummy.tv.feature.home.utils.toVisibleFeed
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator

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

    private var supportPromptDisplayedThisSession = false

    /** Срок приглашения в сообщество наступил и оно ещё не показано — ждёт свободного экрана. */
    private var communityPromptDue = false

    /** Срок предложения Boosty наступил и оно ещё не показано — ждёт свободного экрана. */
    private var boostyPromptDue = false

    /** Ответ на предложение preview-канала не пришёл из хранилища — до него не показываем. */
    private var previewChannelPromptAnswered = true
    private var previewChannelBrowsable = false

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
    private var latestHiddenRecommendations: Set<Int>? = null
    private val optimisticRecommendationChanges = mutableMapOf<Int, Boolean>()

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
                updatePreviewChannelPrompt()
            }
            .launchIn(viewModelScope)
        observeLibraryAnimeIds()
        loadRecentlyAired()
        observeHiddenRecommendations()
        observeSupportPrompt()
        observeAnnouncement()
        observePreviewChannelPrompt()
        observeCommunityPrompt()
        observeBoostyPrompt()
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
                if (currentState.feed == null && currentState.error != null && loadJob?.isActive != true && !connectivityMonitor.isOffline.value) {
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

            HomeState.Event.SupportPromptDismissed -> dismissSupportPrompt()
            HomeState.Event.CommunityPromptDismissed -> hideCommunityPrompt()
            HomeState.Event.CommunityPromptJoinClicked -> {
                hideCommunityPrompt()
                setEffect(HomeState.Effect.OpenUri(COMMUNITY_TELEGRAM_URL))
            }

            HomeState.Event.BoostyPromptDismissed -> hideBoostyPrompt()
            HomeState.Event.BoostyPromptSupportClicked -> {
                hideBoostyPrompt()
                setEffect(HomeState.Effect.OpenUri(BOOSTY_URL))
            }

            HomeState.Event.PreviewChannelPromptAccepted -> answerPreviewChannelPrompt(accepted = true)
            HomeState.Event.PreviewChannelPromptDismissed -> answerPreviewChannelPrompt(accepted = false)

            HomeState.Event.AnnouncementDismissed -> dismissAnnouncement()

            is HomeState.Event.RecommendationHideRequested ->
                setRecommendationHidden(event.animeId, hidden = true)

            is HomeState.Event.RecommendationRestoreRequested ->
                setRecommendationHidden(event.animeId, hidden = false)

            is HomeState.Event.ContinueWatchingRemoveRequested ->
                requestContinueWatchingRemoval(event.entry)

            is HomeState.Event.ContinueWatchingRemoveUndone ->
                undoContinueWatchingRemoval(event.animeId)
        }
    }

    private fun visibleContinueWatching(hiddenIds: Set<Int>) =
        rawContinueWatching.filterNot { it.animeId in hiddenIds }.toImmutableList()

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

    private fun setContinueWatchingRemovalPending(animeId: Int, pending: Boolean) {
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

    // Скрытия приходят и с других экранов («Похожее» в деталях), поэтому набор берём из стора.
    private fun observeHiddenRecommendations() {
        settingsStore.hiddenRecommendationIds
            .onEach { hiddenIds ->
                latestHiddenRecommendations = hiddenIds.toSet()
                val visibleState = hiddenIds.toMutableSet()
                optimisticRecommendationChanges.forEach { (id, hidden) ->
                    if (hidden) visibleState.add(id) else visibleState.remove(id)
                }
                setState { copy(hiddenRecommendationIds = visibleState.toPersistentSet()) }
                applyHiddenRecommendations()
            }
            .launchIn(viewModelScope)
    }

    /** Скрывает тайтл из рекомендаций или возвращает обратно, откатываясь при отказе сервера. */
    private fun setRecommendationHidden(animeId: Int, hidden: Boolean) {
        if (animeId in currentState.pendingRecommendationIds) return
        // Reserve before waiting for the account flow, so rapid clicks cannot enqueue duplicates.
        setState { copy(pendingRecommendationIds = pendingRecommendationIds + animeId) }
        viewModelScope.launch {
            try {
                val authorization = runSuspendCatching { recommendationHandler.isAuthorized() }
                currentCoroutineContext().ensureActive()
                if (authorization.isFailure) {
                    setEffect(HomeState.Effect.ShowToast(UiText.ComposeRes(Res.string.home_recommendation_error)))
                    return@launch
                }
                if (!authorization.getOrThrow()) {
                    setEffect(HomeState.Effect.ShowToast(UiText.ComposeRes(Res.string.home_recommendation_auth_required)))
                    return@launch
                }
                val wasHidden = animeId in currentState.hiddenRecommendationIds
                optimisticRecommendationChanges[animeId] = hidden
                setState {
                    copy(hiddenRecommendationIds = if (hidden) hiddenRecommendationIds + animeId else hiddenRecommendationIds - animeId)
                }
                applyHiddenRecommendations()
                val succeeded = recommendationHandler.setIgnored(animeId, hidden)
                currentCoroutineContext().ensureActive()
                if (succeeded) {
                    val animeName = rawFeed?.sections?.asSequence()
                        ?.flatMap { it.items.asSequence() }
                        ?.firstOrNull { it.action == HomeFeedItemAction.OpenSeries(animeId) }
                        ?.title
                    if (hidden) {
                        analytics.eventRecommendationHidden(animeId, animeName)
                        setEffect(
                            HomeState.Effect.ShowRecommendationUndo(
                                UiText.ComposeRes(Res.string.home_recommendation_hidden),
                                animeId,
                            ),
                        )
                    } else {
                        analytics.eventRecommendationRestored(animeId, animeName)
                    }
                } else {
                    optimisticRecommendationChanges.remove(animeId)
                    rollbackRecommendation(animeId, wasHidden)
                }
            } finally {
                optimisticRecommendationChanges.remove(animeId)
                setState { copy(pendingRecommendationIds = pendingRecommendationIds - animeId) }
            }
        }
    }

    /** Возвращает тайтл в исходное состояние, если сервер не принял изменение. */
    private fun rollbackRecommendation(animeId: Int, wasHidden: Boolean) {
        val restoreHidden = latestHiddenRecommendations?.contains(animeId) ?: wasHidden
        setState {
            copy(
                hiddenRecommendationIds = if (restoreHidden) {
                    hiddenRecommendationIds + animeId
                } else {
                    hiddenRecommendationIds - animeId
                },
                pendingRecommendationIds = pendingRecommendationIds - animeId,
            )
        }
        applyHiddenRecommendations()
        setEffect(
            HomeState.Effect.ShowToast(
                UiText.ComposeRes(Res.string.home_recommendation_error),
            ),
        )
    }

    /** Пересобирает видимую ленту из [rawFeed] с учётом скрытых рекомендаций. */
    private fun applyHiddenRecommendations() {
        val feed = rawFeed ?: return
        val hiddenIds = currentState.hiddenRecommendationIds
        setState {
            copy(feed = feed.toVisibleFeed(hiddenIds))
        }
    }

    /** Следит за тем, когда окно поддержки проекта станет доступно к показу. */
    private fun observeSupportPrompt() {
        viewModelScope.launch { promptsHandler.ensureSupportInitialized() }
        promptsHandler.supportSchedule()
            .onEach(::applySupportPromptSchedule)
            .launchIn(viewModelScope)
    }

    private fun applySupportPromptSchedule(schedule: PromptSchedule) {
        when (schedule) {
            PromptSchedule.Dismissed -> if (!supportPromptDisplayedThisSession) {
                setState { copy(supportPromptVisible = false) }
            }

            PromptSchedule.Waiting -> setState { copy(supportPromptVisible = false) }
            PromptSchedule.Due -> showSupportPromptOnce()
        }
    }

    /** Показывает окно поддержки один раз за сессию и сразу помечает его отработавшим. */
    private fun showSupportPromptOnce() {
        supportPromptDisplayedThisSession = true
        setState { copy(supportPromptVisible = true) }
        updatePreviewChannelPrompt()
        viewModelScope.launch { promptsHandler.markSupportHandled() }
    }

    /** Закрывает окно поддержки и запоминает отказ, чтобы больше не показывать. */
    private fun dismissSupportPrompt() {
        setState { copy(supportPromptVisible = false) }
        updatePreviewChannelPrompt()
        viewModelScope.launch { promptsHandler.markSupportHandled() }
    }

    /** Следит за тем, когда приглашение в сообщество станет доступно к показу. */
    private fun observeCommunityPrompt() {
        viewModelScope.launch { promptsHandler.ensureCommunityInitialized() }
        promptsHandler.communitySchedule()
            .onEach { schedule ->
                communityPromptDue = schedule == PromptSchedule.Due
                if (communityPromptDue) updateCommunityPrompt()
            }
            .launchIn(viewModelScope)
    }

    /** Показывает приглашение один раз, когда оно созрело и поверх главной нет других диалогов. */
    private fun updateCommunityPrompt() {
        if (!communityPromptDue || currentState.communityPromptVisible) return
        if (currentState.supportPromptVisible ||
            currentState.boostyPromptVisible ||
            currentState.announcement != null ||
            currentState.previewChannelPromptVisible
        ) {
            return
        }
        communityPromptDue = false
        setState { copy(communityPromptVisible = true) }
        viewModelScope.launch { promptsHandler.markCommunityHandled() }
    }

    /** Следит за тем, когда предложение поддержать на Boosty станет доступно к показу. */
    private fun observeBoostyPrompt() {
        promptsHandler.boostySchedule()
            .onEach { schedule ->
                boostyPromptDue = schedule == PromptSchedule.Due
                if (boostyPromptDue) updateBoostyPrompt()
            }
            .launchIn(viewModelScope)
    }

    /** Показывает предложение один раз, когда оно созрело и поверх главной нет других диалогов. */
    private fun updateBoostyPrompt() {
        if (!boostyPromptDue || currentState.boostyPromptVisible) return
        if (currentState.supportPromptVisible ||
            currentState.communityPromptVisible ||
            currentState.announcement != null ||
            currentState.previewChannelPromptVisible
        ) {
            return
        }
        boostyPromptDue = false
        setState { copy(boostyPromptVisible = true) }
        viewModelScope.launch { promptsHandler.markBoostyHandled() }
    }

    /** Закрывает предложение; показанным оно уже помечено при появлении. */
    private fun hideBoostyPrompt() {
        setState { copy(boostyPromptVisible = false) }
        updatePreviewChannelPrompt()
    }

    /** Закрывает приглашение; показанным оно уже помечено при появлении. */
    private fun hideCommunityPrompt() {
        setState { copy(communityPromptVisible = false) }
        updatePreviewChannelPrompt()
    }

    /** Следит за ответом пользователя и статусом preview-канала; только на телевизоре. */
    private fun observePreviewChannelPrompt() {
        if (!previewChannel.isSupported) return
        combine(
            lifecycle.previewChannelPromptAnswered,
            previewChannel.previewChannelBrowsable,
        ) { answered, browsable -> answered to browsable }
            .onEach { (answered, browsable) ->
                previewChannelPromptAnswered = answered
                previewChannelBrowsable = browsable
                updatePreviewChannelPrompt()
            }
            .launchIn(viewModelScope)
    }

    /** Показывает предложение, когда оно уместно и не перекрывает другие диалоги главной. */
    private fun updatePreviewChannelPrompt() {
        val visible = shouldOfferPreviewChannel(
            isSupported = previewChannel.isSupported,
            answered = previewChannelPromptAnswered,
            browsable = previewChannelBrowsable,
            hasContinueWatching = currentState.continueWatching.isNotEmpty(),
            otherDialogVisible = currentState.supportPromptVisible ||
                currentState.communityPromptVisible ||
                currentState.boostyPromptVisible ||
                currentState.announcement != null,
        )
        if (visible != currentState.previewChannelPromptVisible) {
            setState { copy(previewChannelPromptVisible = visible) }
        }
        updateCommunityPrompt()
        updateBoostyPrompt()
    }

    /** Запоминает ответ; при согласии открывает системный запрос на добавление канала. */
    private fun answerPreviewChannelPrompt(accepted: Boolean) {
        previewChannelPromptAnswered = true
        setState { copy(previewChannelPromptVisible = false) }
        if (accepted) previewChannel.requestPreviewChannelBrowsable()
        viewModelScope.launch {
            lifecycle.markPreviewChannelPromptAnswered()
        }
    }

    /** Перепроверяет объявление при старте и после каждого обновления фичефлагов. */
    private fun observeAnnouncement() {
        val updates = announcementHandler.updates()
        viewModelScope.launch {
            updates.onStart { emit(Unit) }.collectLatest { checkAnnouncement() }
        }
    }

    /** Пересчитывает показ по текущему конфигу, включая закрытие устаревшего объявления. */
    private suspend fun checkAnnouncement() {
        setState { copy(statusMessage = announcementHandler.statusMessage()) }
        val announcement = when (val result = announcementHandler.resolve()) {
            HomeAnnouncementResult.Disabled, HomeAnnouncementResult.AlreadySeen -> null
            is HomeAnnouncementResult.Show -> result.announcement
        }
        if (currentState.announcement != announcement) {
            setState { copy(announcement = announcement) }
            updatePreviewChannelPrompt()
        }
    }

    /** Закрывает объявление и запоминает его прочитанным. */
    private fun dismissAnnouncement() {
        val id = currentState.announcement?.id ?: return
        setState { copy(announcement = null) }
        updatePreviewChannelPrompt()
        viewModelScope.launch { announcementHandler.markSeen(id) }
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
    private fun applyFeed(feed: HomeFeed, isLoading: Boolean) {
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
