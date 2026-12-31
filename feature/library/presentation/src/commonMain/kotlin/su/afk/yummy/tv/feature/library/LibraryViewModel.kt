package su.afk.yummy.tv.feature.library

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.contentLanguageChanges
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.core.utils.paging.pagingFlow
import su.afk.yummy.tv.domain.anime.usecase.GetMeaningfulAnimeProgressUseCase
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.RemoveCachedContinueWatchingUseCase
import su.afk.yummy.tv.domain.library.model.RemoteLibrarySyncResult
import su.afk.yummy.tv.domain.library.model.WatchHistoryEntry
import su.afk.yummy.tv.domain.library.usecase.GetWatchHistoryPageUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryItemsUseCase
import su.afk.yummy.tv.domain.library.usecase.RemoveLibraryItemUseCase
import su.afk.yummy.tv.domain.library.usecase.SetLibraryFavoriteUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.domain.watching.utils.formatWatchProgressClock
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.library.di.LibraryTabStateStorage
import su.afk.yummy.tv.feature.library.handler.RemoteLibrarySyncHandler
import su.afk.yummy.tv.feature.library.mapper.toLibraryTab
import su.afk.yummy.tv.feature.library.model.LibraryRemoveTarget
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.navigator.LibraryListTransferDestination
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_remote_continue_progress_toast
import su.afk.yummy.tv.feature.library.utils.buildLibraryTabItems
import su.afk.yummy.tv.feature.library.utils.historyProgressKey
import su.afk.yummy.tv.feature.library.utils.userAnimeList
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.getPlayerDest
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class LibraryViewModel internal constructor(
    private val tabStorage: LibraryTabStateStorage,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val detailsNavigator: IDetailsNavigator,
    private val playerNavigator: IPlayerNavigator,
    private val observeLibraryItems: ObserveLibraryItemsUseCase,
    private val removeLibraryItem: RemoveLibraryItemUseCase,
    private val setLibraryFavorite: SetLibraryFavoriteUseCase,
    private val settingsStore: YaniAccountSettingsStore,
    private val appearance: AppearanceSettingsStore,
    private val getCachedHomeFeed: GetCachedHomeFeedUseCase,
    private val observeContinueWatching: ObserveContinueWatchingUseCase,
    private val removeCachedContinueWatching: RemoveCachedContinueWatchingUseCase,
    private val remoteLibrarySyncHandler: RemoteLibrarySyncHandler,
    private val resolveContinueWatchingLaunch: ResolveContinueWatchingLaunchUseCase,
    private val getWatchHistoryPage: GetWatchHistoryPageUseCase,
    private val getMeaningfulVideoProgress: GetMeaningfulAnimeProgressUseCase,
    private val analytics: LibraryAnalytics,
) : BaseViewModel<LibraryState.State, LibraryState.Event, LibraryState.Effect>() {

    override fun createInitialState() = LibraryState.State(
        watchHistory = createWatchHistoryFlow(),
        selectedTab = tabStorage.read(KEY_SELECTED_TAB)
            ?.let { runCatching { LibraryTab.valueOf(it) }.getOrNull() }
            ?.takeIf { it in LibraryTab.entries }
            ?: LibraryTab.CONTINUE_WATCHING,
    )

    private companion object {
        const val KEY_SELECTED_TAB = "selectedTab"
    }

    private var remoteSyncJob: Job? = null
    private var lastRemoteSyncSuccess: TimeMark? = null
    private var signedInUserId: Int = 0

    init {
        analytics.eventScreenOpened()
        observeLibraryItems()
            .onEach { entries ->
                setState {
                    copy(
                        items = entries.toImmutableList(),
                        tabItems = buildLibraryTabItems(entries, sort, sortDirection),
                        isLibraryLoaded = true,
                    )
                }
            }
            .launchIn(viewModelScope)

        observeContinueWatching()
            .onEach { items ->
                setState {
                    copy(
                        continueWatching = items.toImmutableList(),
                        isContinueWatchingLoaded = true,
                    )
                }
            }
            .launchIn(viewModelScope)
        loadCachedContinueWatching()
        loadHistoryLocalProgress()
        settingsStore.yaniUserId
            .onEach { userId ->
                if (signedInUserId != userId) {
                    cancelRemoteSync()
                    lastRemoteSyncSuccess = null
                }
                signedInUserId = userId
                if (userId > 0) {
                    setState { copy(isSignedIn = true) }
                    refreshRemoteLists()
                } else {
                    setState {
                        copy(
                            isSignedIn = false,
                            isRemoteLoading = false,
                            remoteError = null,
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
        // Названия в списках приходят на языке контента: при его смене запрашиваем списки заново.
        settingsStore.contentLanguageChanges()
            .onEach { if (signedInUserId > 0) refreshRemoteLists() }
            .launchIn(viewModelScope)
        appearance.libraryContinueWatchingCardSize
            .onEach { size ->
                setState { copy(continueWatchingCardSize = size) }
            }
            .launchIn(viewModelScope)
        appearance.showLibraryTitleYear
            .onEach { enabled ->
                setState { copy(showTitleYear = enabled) }
            }
            .launchIn(viewModelScope)
        appearance.libraryTabOrder
            .onEach { order ->
                val tabs = order.map { it.toLibraryTab() }.toImmutableList()
                // Первая вкладка закреплена («История»), поэтому по умолчанию открывается вторая.
                val defaultTab = tabs.getOrElse(1) { tabs.first() }
                val hasChosenTab = tabStorage.contains(KEY_SELECTED_TAB)
                setState {
                    copy(
                        tabs = tabs,
                        selectedTab = if (hasChosenTab && selectedTab in tabs) selectedTab else defaultTab,
                    )
                }
            }
            .launchIn(viewModelScope)
        appearance.librarySort
            .onEach { sort ->
                setState {
                    copy(
                        sort = sort,
                        tabItems = buildLibraryTabItems(items, sort, sortDirection),
                    )
                }
            }
            .launchIn(viewModelScope)
        appearance.librarySortDirection
            .onEach { direction ->
                setState {
                    copy(
                        sortDirection = direction,
                        tabItems = buildLibraryTabItems(items, sort, direction),
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: LibraryState.Event) {
        when (event) {
            LibraryState.Event.ListTransferSelected -> nav.navigate(LibraryListTransferDestination)

            is LibraryState.Event.AnimeSelected -> {
                analytics.eventAnimeSelected(event.animeId, currentState.selectedTab, event.animeName)
                openDetails(event.animeId)
            }

            is LibraryState.Event.ContinueWatchingSelected -> {
                analytics.eventContinueWatchingSelected(event.entry)
                launchContinueWatching(event.entry)
            }

            is LibraryState.Event.ContinueWatchingDetailsSelected -> {
                analytics.eventContinueWatchingDetailsSelected(event.entry)
                openDetails(event.entry.animeId)
            }

            is LibraryState.Event.HistorySelected -> launchHistory(event.entry)

            is LibraryState.Event.HistoryDetailsSelected -> openDetails(event.animeId)

            is LibraryState.Event.TabSelected -> {
                if (
                    event.tab in currentState.tabs &&
                    event.tab != currentState.selectedTab
                ) {
                    analytics.eventTabSelected(event.tab)
                    setState { copy(selectedTab = event.tab) }
                    tabStorage.save(KEY_SELECTED_TAB, event.tab.name)
                }
            }

            is LibraryState.Event.SortSelected -> {
                if (event.sort != currentState.sort) {
                    analytics.eventSortSelected(event.sort, currentState.sortDirection)
                    viewModelScope.launch { appearance.setLibrarySort(event.sort) }
                }
            }

            LibraryState.Event.SortDirectionToggled -> {
                val direction = currentState.sortDirection.toggled()
                analytics.eventSortSelected(currentState.sort, direction)
                viewModelScope.launch { appearance.setLibrarySortDirection(direction) }
            }

            LibraryState.Event.ScreenResumed -> {
                refreshRemoteListsIfStale()
                loadCachedContinueWatching()
                loadHistoryLocalProgress()
            }

            LibraryState.Event.RetrySelected -> {
                analytics.eventRetry()
                refreshRemoteLists(forceRefresh = true)
            }

            LibraryState.Event.RefreshRequested -> refreshRemoteLists(forceRefresh = true)

            is LibraryState.Event.RemoveEntry -> removeEntry(event)

            is LibraryState.Event.RemoveWatchProgress ->
                removeWatchProgress(event.entry)

            LibraryState.Event.SignInSelected -> nav.switchRoot(RootTab.ACCOUNT)

            LibraryState.Event.OpenCatalogSelected -> nav.switchRoot(RootTab.CATALOG)
        }
    }

    private fun removeWatchProgress(entry: HomeContinueWatchingItem) {
        val animeId = entry.animeId
        if (animeId in currentState.pendingProgressRemovalIds) return
        analytics.eventRemoveWatchProgress(animeId, entry.animeTitle)
        setState { copy(pendingProgressRemovalIds = pendingProgressRemovalIds + animeId, localRemovalError = null) }
        viewModelScope.launch {
            try {
                suppressContinueWatchingLocally(animeId)
                setEffect(LibraryState.Effect.ItemRemoved)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(localRemovalError = UiText.Failure(error)) }
            } finally {
                setState { copy(pendingProgressRemovalIds = pendingProgressRemovalIds - animeId) }
            }
        }
    }

    private fun loadCachedContinueWatching() {
        viewModelScope.launch {
            runSuspendCatching { getCachedHomeFeed() }
        }
    }

    private suspend fun suppressContinueWatchingLocally(animeId: Int) {
        removeCachedContinueWatching(animeId)
    }

    private fun loadHistoryLocalProgress() {
        viewModelScope.launch {
            val lookup = getMeaningfulVideoProgress()
                .associateBy { it.historyProgressKey }
                .toImmutableMap()
            setState { copy(historyLocalProgress = lookup) }
        }
    }

    private fun openDetails(animeId: Int) {
        nav.navigate(detailsNavigator.getDetailsDest(animeId))
    }

    private fun cancelRemoteSync() {
        remoteSyncJob?.cancel()
        remoteSyncJob = null
    }

    private fun refreshRemoteListsIfStale() {
        if (signedInUserId <= 0) return
        if (remoteSyncJob?.isActive == true ||
            lastRemoteSyncSuccess?.elapsedNow()?.let { it < 1.minutes } == true
        ) {
            return
        }
        refreshRemoteLists()
    }

    private fun refreshRemoteLists(forceRefresh: Boolean = false) {
        val owner = signedInUserId
        if (owner <= 0) return
        cancelRemoteSync()
        setState { copy(isRemoteLoading = true, remoteError = null) }
        remoteSyncJob = viewModelScope.launch {
            try {
                when (val result = remoteLibrarySyncHandler.loadRemoteLists(owner, forceRefresh = forceRefresh)) {
                    is RemoteLibrarySyncResult.Success -> {
                        ensureActive()
                        lastRemoteSyncSuccess = TimeSource.Monotonic.markNow()
                        result.pushErrors.forEach { analytics.eventLoadError(it) }
                        setState {
                            copy(
                                isRemoteLoading = false,
                                remoteError = result.pushErrors.firstOrNull()?.let { UiText.Failure(it) },
                            )
                        }
                    }

                    is RemoteLibrarySyncResult.Failure -> {
                        ensureActive()
                        analytics.eventLoadError(result.error)
                        setState {
                            copy(
                                isRemoteLoading = false,
                                remoteError = UiText.Failure(result.error),
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                analytics.eventLoadError(e)
                setState {
                    copy(
                        isRemoteLoading = false,
                        remoteError = UiText.Failure(e),
                    )
                }
            }
        }
    }

    private fun removeEntry(event: LibraryState.Event.RemoveEntry) {
        if (event.animeId in currentState.pendingRemovalAnimeIds) return
        val shouldRemoveRemote = signedInUserId > 0
        val selectedTab = currentState.selectedTab
        analytics.eventRemoveEntry(
            animeId = event.animeId,
            animeName = currentState.tabItems[selectedTab]?.firstOrNull { it.animeId == event.animeId }?.title,
            tab = selectedTab,
            target = event.target,
            remote = shouldRemoveRemote,
            list = if (shouldRemoveRemote && event.target == LibraryRemoveTarget.LIST) {
                selectedTab.userAnimeList()
            } else {
                null
            },
        )
        setState { copy(pendingRemovalAnimeIds = pendingRemovalAnimeIds + event.animeId, localRemovalError = null) }
        viewModelScope.launch {
            try {
                if (shouldRemoveRemote) {
                    remoteLibrarySyncHandler.removeRemoteEntry(event.animeId, event.target)
                        .onSuccess { removeLocalEntry(event) }
                        .onFailure { error ->
                            analytics.eventRemoveError(event.target, error)
                            setState { copy(remoteError = UiText.Failure(error)) }
                        }
                } else {
                    removeLocalEntry(event)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                analytics.eventRemoveError(event.target, error)
                setState { copy(localRemovalError = UiText.Failure(error)) }
            } finally {
                setState { copy(pendingRemovalAnimeIds = pendingRemovalAnimeIds - event.animeId) }
            }
        }
    }

    private suspend fun removeLocalEntry(event: LibraryState.Event.RemoveEntry) {
        when (event.target) {
            LibraryRemoveTarget.LIST -> removeLibraryItem(event.animeId)
            LibraryRemoveTarget.FAVORITE -> setLibraryFavorite(
                event.animeId,
                title = "",
                poster = null,
                year = null,
                favorite = false,
            )
        }
        setEffect(LibraryState.Effect.ItemRemoved)
    }

    private fun launchContinueWatching(entry: HomeContinueWatchingItem) {
        if (currentState.launchingContinueWatchingAnimeId != null) return
        setState { copy(launchingContinueWatchingAnimeId = entry.animeId) }
        viewModelScope.launch {
            try {
                val result = resolveContinueWatchingLaunch(
                    entry,
                    settingsStore.currentUserId() > 0,
                )
                if (result == null) {
                    nav.navigate(detailsNavigator.getDetailsDest(entry.animeId))
                    return@launch
                }
                result.remoteProgressSwitch?.let { progress ->
                    setEffect(
                        LibraryState.Effect.ShowToast(
                            UiText.ComposeRes(
                                Res.string.library_remote_continue_progress_toast,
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

    private fun launchHistory(entry: WatchHistoryEntry) {
        nav.navigate(detailsNavigator.getEpisodesDest(entry.animeId, entry.episode))
    }

    private fun createWatchHistoryFlow() = pagingFlow(
        viewModelScope,
        pageSize = 100,
        // Пересмотр и разные озвучки дают повторы animeId+серия, поэтому в ключ входит
        // время просмотра: дедуплицируется ровно «сервер отдал запись на двух страницах».
        itemKey = { "${it.animeId}:${it.episode}:${it.watchedAtSeconds}" },
    ) { limit, offset ->
        getWatchHistoryPage(limit, offset)
    }
}
