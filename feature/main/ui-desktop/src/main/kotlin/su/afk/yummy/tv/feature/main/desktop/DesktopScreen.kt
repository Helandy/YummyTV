package su.afk.yummy.tv.feature.main.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.designsystem.desktop.DesktopScaffold
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_comments
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.feature.details.desktop.ViewingOrderDesktopScreen
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.desktop.SubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.account.desktop.MySubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsState
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.desktop.AccountDesktopScreen
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.desktop.CatalogSearchDesktopScreen
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.community.desktop.CommentsDesktopScreen
import su.afk.yummy.tv.feature.community.desktop.ReviewsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.DetailsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.ScreenshotsDesktopScreen
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.faq.FaqViewModel
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.desktop.HomeDesktopScreen
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.desktop.LibraryDesktopScreen
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavigationManager
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.main.desktop.progress.DesktopProgressTracker
import su.afk.yummy.tv.feature.main.desktop.view.FaqDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.SitePagesDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.ImageViewerDesktop
import su.afk.yummy.tv.feature.main.desktop.view.Sidebar
import su.afk.yummy.tv.feature.main.desktop.view.WatchLaterDesktopScreen
import su.afk.yummy.tv.feature.watchlater.WatchLaterViewModel
import su.afk.yummy.tv.domain.watchlater.usecase.AddWatchLaterEpisodeUseCase
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.player.desktop.PlayerDesktopScreen
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackViewModel
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.desktop.ScheduleDesktopScreen
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.desktop.SettingsDesktopScreen
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel
import su.afk.yummy.tv.feature.videodownload.desktop.DownloadsDesktopScreen

@Composable
fun DesktopScreen(koin: Koin) {
    val window = desktopViewModel { koin.get<DesktopWindowViewModel>() }
    val engine = remember(koin) { koin.get<PlaybackEngine>() }
    val options by window.options.collectAsState()
    val progress = remember(koin, engine) {
        val account = koin.get<YaniAccountSettingsStore>()
        val store = koin.get<WatchProgressStorage>()
        DesktopProgressTracker(
            engine = engine,
            currentOwner = { runCatching { runBlocking { account.yaniUserId.first() } }.getOrNull() },
            save = { owner, player, position, duration ->
                withContext(AccountDataOwner(owner)) {
                    val previous = store.get(player.animeId, player.episode)?.updatedAt ?: 0L
                    store.save(
                        animeId = player.animeId,
                        episode = player.episode,
                        videoId = player.videoId,
                        episodeUrl = player.streamUrl,
                        positionMs = position,
                        durationMs = duration,
                        updatedAt = maxOf(System.currentTimeMillis(), previous + 1),
                        animeTitle = player.animeTitle,
                        posterUrl = player.posterUrl,
                        playerName = player.playerName,
                        dubbing = player.dubbing,
                        screenshotUrl = player.screenshotUrl,
                    )
                }
            },
        )
    }
    DisposableEffect(progress) { onDispose { progress.close() } }
    val controller = remember(progress) { DesktopAppController(openMedia = progress::open) }
    val navigationManager = remember(koin) { koin.get<DesktopNavigationManager>() }
    DisposableEffect(navigationManager, controller) {
        navigationManager.attach(controller)
        onDispose { navigationManager.detach(controller) }
    }

    val homeVm = desktopViewModel { koin.get<HomeViewModel>() }
    val catalogVm = desktopViewModel { koin.get<CatalogViewModel>() }
    val libraryVm = desktopViewModel { koin.get<LibraryViewModel>() }
    val accountVm = desktopViewModel { koin.get<AccountViewModel>() }
    val homeGrid = rememberLazyGridState()
    val searchGrid = rememberLazyGridState()

    DesktopScaffold(
        appTheme = options.palette,
        backgroundStyle = options.backgroundStyle(),
        modifier = Modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            if (event.key == Key.Escape && !controller.isSitePagesOpen && (controller.currentDetails != null || controller.isFaqOpen || controller.isMySubscriptionsOpen || controller.openSubscriptionsAnimeId != null || controller.openViewingOrderAnimeId != null || controller.openScreenshotsAnimeId != null)) {
                controller.navigateBack()
                return@onPreviewKeyEvent true
            }
            val state = engine.state.value
            if (controller.section != Section.Player || !state.ready) return@onPreviewKeyEvent false
            when {
                event.key == Key.F11 -> engine.toggleFullscreen()
                event.isCtrlPressed && event.key == Key.Spacebar -> engine.togglePause()
                event.isCtrlPressed && event.key == Key.DirectionLeft -> engine.seek(state.positionSeconds - 10)
                event.isCtrlPressed && event.key == Key.DirectionRight -> engine.seek(state.positionSeconds + 10)
                else -> return@onPreviewKeyEvent false
            }
            true
        },
        navigation = { wide ->
            val expanded = wide && controller.sidebarExpandedPref
            Sidebar(
                section = controller.section,
                expanded = expanded,
                theme = options.theme,
                select = controller::selectSection,
                toggle = { controller.toggleSidebar(expanded) },
                changeTheme = window::changeTheme,
            )
        },
    ) { wide ->
        val details = controller.currentDetails
        when {
            controller.openViewingOrderAnimeId != null -> {
                val animeId = checkNotNull(controller.openViewingOrderAnimeId)
                key(animeId, koin) {
                    val presenter = desktopViewModel { koin.get<ViewingOrderViewModel.Factory>().create(animeId) }
                    val viewingOrderState by presenter.state.collectAsState()
                    ViewingOrderDesktopScreen(state = viewingOrderState, onEvent = presenter::setEvent)
                }
            }
            controller.openSubscriptionsAnimeId != null -> {
                val animeId = checkNotNull(controller.openSubscriptionsAnimeId)
                key(animeId, koin) {
                    val presenter = desktopViewModel { koin.get<SubscriptionsViewModel.Factory>().create(animeId) }
                    val subscriptionState by presenter.state.collectAsState()
                    SubscriptionsDesktopScreen(state = subscriptionState, onEvent = presenter::setEvent)
                }
            }
            controller.isMySubscriptionsOpen -> key(koin) {
                val presenter = desktopViewModel {
                    MySubscriptionsViewModel(
                        errorHandler = koin.get(),
                        retryStorage = koin.get(),
                        back = controller::navigateBack,
                        openDetails = { id -> controller.openDetails(DesktopAnimeDestination(id = id, title = "")) },
                        getAccountSession = koin.get(),
                        getVideoSubscriptions = koin.get(),
                    )
                }
                LaunchedEffect(presenter) { presenter.setEvent(MySubscriptionsState.Event.ScreenShown) }
                val subscriptionsState by presenter.state.collectAsState()
                MySubscriptionsDesktopScreen(state = subscriptionsState, onEvent = presenter::setEvent)
            }
            controller.isSitePagesOpen -> key(koin) {
                val sitePagesVm = desktopViewModel { koin.get<SitePagesViewModel>() }
                val pagesState by sitePagesVm.state.collectAsState()
                SitePagesDesktopScreen(state = pagesState, onEvent = sitePagesVm::setEvent)
            }
            controller.isFaqOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<FaqViewModel>() }
                FaqDesktopScreen(onEvent = presenter::setEvent)
            }
            controller.openScreenshotsAnimeId != null -> {
                val animeId = checkNotNull(controller.openScreenshotsAnimeId)
                key(animeId, koin) {
                    val presenter = desktopViewModel { koin.get<ScreenshotsViewModel.Factory>().create(animeId) }
                    val screenshotState by presenter.state.collectAsState()
                    ScreenshotsDesktopScreen(state = screenshotState, onEvent = presenter::setEvent)
                }
            }
            controller.section == Section.Player -> key(engine, options.mirrorBaseUrl, options.mirrorHeaderName, options.mirrorToken) {
                val playerScope = rememberCoroutineScope()
                val presenter = remember(playerScope) {
                    koin.get<PlaybackViewModel> {
                        parametersOf(playerScope, controller.playerLink, controller::updatePlayerLink, { url: String ->
                            progress.open(DesktopNavKey.Player(url))
                        })
                    }
                }
                LaunchedEffect(controller.playerLink) {
                    presenter.syncExternalUrl(controller.playerLink)
                }
                val state by presenter.state.collectAsState()
                PlayerDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                )
            }

            details != null -> key(details.id, koin) {
                val presenter = desktopViewModel {
                    koin.get<DetailsViewModel.Factory>().create(details.id, false)
                }
                val state by presenter.state.collectAsState()
                DetailsDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                    wide = wide,
                    fallbackTitle = details.title,
                    fallbackPoster = details.posterUrl,
                    showEpisodes = details.showEpisodes,
                    pendingEpisode = details.pendingEpisode,
                    onAddWatchLater = { video ->
                        koin.get<AddWatchLaterEpisodeUseCase>()(
                            animeId = details.id,
                            episode = video.episode,
                            animeTitle = state.details?.title ?: details.title,
                            posterUrl = state.details?.poster?.big ?: details.posterUrl.orEmpty(),
                            screenshotUrl = "",
                        )
                    },
                    onPlayVideo = { video ->
                        val actual = state.details
                        controller.playVideo(
                            video = video,
                            title = actual?.title ?: details.title,
                            posterUrl = actual?.poster?.big ?: actual?.poster?.medium ?: actual?.poster?.small ?: details.posterUrl,
                        )
                    },
                    onDownloadVideo = { video ->
                        window.enqueueEpisode(
                            animeId = details.id,
                            dubbing = video.dubbing,
                            title = state.details?.title ?: details.title,
                            episode = video.episode.toString(),
                            url = video.iframeUrl,
                        )
                        controller.selectSection(Section.Downloads)
                    },
                )
            }

            controller.section == Section.WatchLater -> key(koin) {
                val presenter = desktopViewModel { koin.get<WatchLaterViewModel>() }
                val state by presenter.state.collectAsState()
                WatchLaterDesktopScreen(state = state, onEvent = presenter::setEvent)
            }

            controller.section == Section.Account -> {
                LaunchedEffect(Unit) {
                    accountVm.setEvent(AccountState.Event.ScreenShown)
                }
                val state by accountVm.state.collectAsState()
                AccountDesktopScreen(
                    state = state,
                    effect = accountVm.effect,
                    onEvent = accountVm::setEvent,
                    onSubscriptions = { controller.navigate(MySubscriptionsDestination) },
                )
            }

            controller.section == Section.Library || controller.section == Section.History -> {
                LaunchedEffect(controller.section) {
                    if (controller.section == Section.History) {
                        libraryVm.setEvent(LibraryState.Event.TabSelected(LibraryTab.HISTORY))
                    }
                    libraryVm.setEvent(LibraryState.Event.ScreenResumed)
                }
                val state by libraryVm.state.collectAsState()
                LibraryDesktopScreen(
                    state = state,
                    effect = libraryVm.effect,
                    onEvent = libraryVm::setEvent,
                    cardSize = options.cardSize,
                    onOpenAnime = { animeId, title, posterUrl, _ ->
                        controller.openDetails(DesktopAnimeDestination(id = animeId, title = title, posterUrl = posterUrl))
                    },
                )
            }

            controller.section == Section.Settings -> key(window) {
                val presenter = desktopViewModel { koin.get<ClientSettingsViewModel>() }
                LaunchedEffect(options) { presenter.sync(options) }
                val state by presenter.state.collectAsState()
                SettingsDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                )
            }

            controller.section == Section.Downloads -> key(koin) {
                val downloadsScope = rememberCoroutineScope()
                val presenter = desktopViewModel {
                    koin.get<DownloadQueueViewModel<String, DownloadTask>> { parametersOf(downloadsScope) }
                }
                val state by presenter.state.collectAsState()
                DownloadsDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                    onOpen = controller::openLocalFile,
                )
            }

            controller.section == Section.Schedule -> key(koin) {
                val presenter = desktopViewModel { koin.get<ScheduleViewModel>() }
                val state by presenter.state.collectAsState()
                ScheduleDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }

            controller.section == Section.Catalog -> {
                val state by catalogVm.state.collectAsState()
                CatalogSearchDesktopScreen(
                    state = state,
                    effect = catalogVm.effect,
                    onEvent = catalogVm::setEvent,
                    cardSize = options.cardSize,
                    grid = searchGrid,
                    onOpenItem = { item ->
                        controller.openDetails(
                            DesktopAnimeDestination(
                                id = item.id,
                                title = item.title,
                                posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small,
                            ),
                        )
                    },
                )
            }

            else -> {
                val state by homeVm.state.collectAsState()
                HomeDesktopScreen(
                    state = state,
                    effect = homeVm.effect,
                    onEvent = homeVm::setEvent,
                    cardSize = options.cardSize,
                    grid = homeGrid,
                    onOpenAnime = { animeId, title, posterUrl, _, _, _ ->
                        controller.openDetails(DesktopAnimeDestination(id = animeId, title = title, posterUrl = posterUrl))
                    },
                    onSearchSimilar = { query ->
                        controller.selectSection(Section.Catalog)
                        catalogVm.setEvent(CatalogState.Event.ExternalSearchSubmitted(query))
                    },
                )
            }
        }
    }

    controller.openImageDestination?.let { destination ->
        key(destination) {
            val saver = remember(koin) { koin.get<DesktopImageSaver>() }
            ImageViewerDesktop(destination, saver, onClose = controller::navigateBack)
        }
    }

    controller.openCommentsDestination?.let { destination ->
        key(destination, koin) {
            val vm = desktopViewModel {
                koin.get<CommentsViewModel.Factory>().create(
                    destination.targetType,
                    destination.targetId,
                    destination.totalCount,
                    destination.showDetailsAction,
                )
            }
            val state by vm.state.collectAsState()
            DialogWindow(
                onCloseRequest = controller::closeDiscussions,
                state = rememberDialogState(width = 740.dp, height = 640.dp),
                title = stringResource(Res.string.community_comments),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    CommentsDesktopScreen(
                        state = state,
                        effect = vm.effect,
                        onEvent = vm::setEvent,
                        onClose = controller::closeDiscussions,
                    )
                }
            }
        }
    }

    controller.openReviewsForAnimeId?.let { animeId ->
        key(animeId, koin) {
            val vm = desktopViewModel {
                koin.get<ReviewsListViewModel.Factory>().create(animeId)
            }
            val state by vm.state.collectAsState()
            DialogWindow(
                onCloseRequest = controller::closeDiscussions,
                state = rememberDialogState(width = 740.dp, height = 640.dp),
                title = stringResource(Res.string.community_reviews),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    ReviewsDesktopScreen(
                        state = state,
                        effect = vm.effect,
                        onEvent = vm::setEvent,
                        onClose = controller::closeDiscussions,
                    )
                }
            }
        }
    }
}
