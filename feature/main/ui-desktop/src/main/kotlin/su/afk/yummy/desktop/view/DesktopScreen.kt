package su.afk.yummy.desktop.view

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
import org.koin.core.Koin
import su.afk.yummy.desktop.DesktopServices
import su.afk.yummy.desktop.account.AccountDesktopScreen
import su.afk.yummy.desktop.community.CommentsDesktopScreen
import su.afk.yummy.desktop.community.ReviewsDesktopScreen
import su.afk.yummy.desktop.designsystem.DesktopScaffold
import su.afk.yummy.desktop.downloads.DownloadsDesktopScreen
import su.afk.yummy.desktop.handler.DesktopAppController
import su.afk.yummy.desktop.library.LibraryDesktopScreen
import su.afk.yummy.desktop.model.DesktopAnimeDestination
import su.afk.yummy.desktop.model.Section
import su.afk.yummy.desktop.navigation.DesktopNavigationManager
import su.afk.yummy.desktop.resources.Res
import su.afk.yummy.desktop.resources.community_comments
import su.afk.yummy.desktop.resources.community_reviews
import su.afk.yummy.desktop.schedule.ScheduleDesktopScreen
import su.afk.yummy.desktop.settings.SettingsDesktopScreen
import su.afk.yummy.downloads.data.DownloadTask
import su.afk.yummy.downloads.presentation.DownloadQueueActions
import su.afk.yummy.downloads.presentation.DownloadQueueViewModel
import su.afk.yummy.dreamerscast.DreamerscastResolver
import su.afk.yummy.playback.DesktopPlaybackEngine
import su.afk.yummy.playback.PlaybackViewModel
import su.afk.yummy.settings.presentation.ClientSettingsViewModel
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel

@Composable
fun DesktopScreen(
    koin: Koin,
    resolver: DreamerscastResolver,
    engine: DesktopPlaybackEngine,
    services: DesktopServices,
) {
    val options by services.settings.state.collectAsState()
    val controller = remember(services, engine) { DesktopAppController(services, engine) }
    val navigationManager = remember(koin) { koin.get<DesktopNavigationManager>() }
    DisposableEffect(navigationManager, controller) {
        navigationManager.attach(controller)
        onDispose { navigationManager.detach(controller) }
    }

    val homeVm = remember(koin) { koin.get<HomeViewModel>() }
    val catalogVm = remember(koin) { koin.get<CatalogViewModel>() }
    val libraryVm = remember(koin) { koin.get<LibraryViewModel>() }
    val accountVm = remember(koin) { koin.get<AccountViewModel>() }
    val homeGrid = rememberLazyGridState()
    val searchGrid = rememberLazyGridState()

    DesktopScaffold(
        appTheme = options.palette,
        backgroundStyle = options.backgroundStyle(),
        modifier = Modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            if (event.key == Key.Escape && controller.currentDetails != null) {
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
                changeTheme = { nextTheme -> services.settings.update { copy(theme = nextTheme) } },
            )
        },
    ) { wide ->
        val details = controller.currentDetails
        when {
            controller.section == Section.Player -> key(engine, resolver) {
                val playerScope = rememberCoroutineScope()
                val presenter = remember(engine, resolver) {
                    PlaybackViewModel(
                        engine = engine,
                        resolver = resolver,
                        scope = playerScope,
                        initialUrl = controller.playerLink,
                        onUrlChange = controller::updatePlayerLink,
                    )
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
                val presenter = remember(details.id, koin) {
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
                    onPlayVideo = controller::playVideo,
                    onDownloadVideo = { video ->
                        val name = "${state.details?.title ?: details.title} - ${video.episode}"
                        controller.enqueueDownload(name, video.iframeUrl)
                    },
                )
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

            controller.section == Section.Settings -> key(services.settings) {
                val presenter = remember(services.settings) { ClientSettingsViewModel(services.settings) }
                LaunchedEffect(options) { presenter.sync(options) }
                val state by presenter.state.collectAsState()
                SettingsDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                )
            }

            controller.section == Section.Downloads -> key(services.downloads) {
                val downloadsScope = rememberCoroutineScope()
                val presenter = remember(services.downloads) {
                    DownloadQueueViewModel(
                        repository = DownloadQueueActions<String>(
                            services.downloads::pause,
                            services.downloads::resume,
                            services.downloads::delete,
                        ),
                        scope = downloadsScope,
                        idOf = DownloadTask::id,
                        tasks = services.downloads.tasks,
                        enqueue = services.downloads::enqueue,
                        open = services.downloads::open,
                    )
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
                val presenter = remember(koin) { koin.get<ScheduleViewModel>() }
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

    controller.openCommentsForAnimeId?.let { animeId ->
        key(animeId, koin) {
            val vm = remember(animeId, koin) {
                koin.get<CommentsViewModel.Factory>().create(CommentTargetType.ANIME, animeId, null, false)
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
            val vm = remember(animeId, koin) {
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
