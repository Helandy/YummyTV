package su.afk.yummy.tv.feature.main.desktop

import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.main.desktop.view.DesktopGuide
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey

import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.zIndex
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.designsystem.desktop.DesktopScaffold
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.desktop.CatalogSearchDesktopScreen
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.desktop.HomeDesktopScreen
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.desktop.LibraryDesktopScreen
import su.afk.yummy.tv.feature.library.desktop.ListTransferDesktopScreen
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopEpisodeNoticeHandler
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section
import su.afk.yummy.tv.feature.main.desktop.navigation.*
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavigationManager
import su.afk.yummy.tv.feature.main.desktop.progress.DesktopProgressTracker
import su.afk.yummy.tv.feature.main.desktop.view.Sidebar
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.player.desktop.PlayerDesktopScreen
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackViewModel
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel
import su.afk.yummy.tv.feature.settings.desktop.SettingsDesktopScreen
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.videodownload.DesktopDownloadsViewModel

@Composable
fun DesktopScreen(koin: Koin, links: Flow<String> = emptyFlow(), notifyEpisode: (String) -> Unit = {}) {
    var isLibraryTransferOpen by remember { mutableStateOf(false) }
    val transfers = desktopViewModel { koin.get<DesktopDownloadsViewModel>() }
    val window = desktopViewModel { koin.get<DesktopWindowViewModel>() }
    val engine = remember(koin) { koin.get<PlaybackEngine>() }
    val account = remember(koin) { koin.get<YaniAccountSettingsStore>() }
    val accountOwner = remember(account) { AtomicInteger(0) }
    LaunchedEffect(account) {
        account.yaniUserId.collect { accountOwner.set(it) }
    }
    val options by window.options.collectAsState()
    val mainOptions by window.main.collectAsState(null)
    val seasonal by window.seasonal.collectAsState(false)
    val recording by window.recording.collectAsState(false)
    val log = remember { DesktopSectionLog() }
    val owner by account.yaniUserId.collectAsState(-1)
    val alerts = remember(owner) { SnackbarHostState() }
    LaunchedEffect(owner) {
        if (owner >= 0) koin.get<DesktopEpisodeNoticeHandler>().notices(owner).collect {
            runCatching { notifyEpisode(it) }
            alerts.showSnackbar(it)
        }
    }
    val progress = remember(koin, engine, accountOwner) {
        val store = koin.get<WatchProgressStorage>()
        DesktopProgressTracker(
            engine = engine,
            currentOwner = { accountOwner.get().takeIf { it > 0 } },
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
    LaunchedEffect(controller.section) {
        if (controller.section != Section.Library && controller.section != Section.History) {
            isLibraryTransferOpen = false
        }
    }
    val navigationManager = remember(koin) { koin.get<DesktopNavigationManager>() }
    DisposableEffect(navigationManager, controller) {
        navigationManager.attach(controller)
        onDispose { navigationManager.detach(controller) }
    }

    val homeVm = desktopViewModel { koin.get<HomeViewModel>() }
    LaunchedEffect(links) {
        links.collectLatest { input ->
            when (val target = parseDesktopLink(input)) {
                is DesktopExternalLink.Title -> controller.navigate(DetailsSiteLinkDestination(target.slug))
                is DesktopExternalLink.Continue -> {
                    val entry = withTimeoutOrNull(3500) {
                        homeVm.state.map { it.continueWatching.firstOrNull { row -> row.animeId == target.id } }.filterNotNull().first()
                    }
                    if (entry == null) controller.navigate(DesktopNavKey.Episodes(target.id))
                    else homeVm.setEvent(HomeState.Event.ContinueWatchingSelected(entry))
                }
                null -> Unit
            }
        }
    }
    val catalogVm = desktopViewModel { koin.get<CatalogViewModel>() }
    val libraryVm = desktopViewModel { koin.get<LibraryViewModel>() }
    val transferVm = if (isLibraryTransferOpen) desktopViewModel {
        koin.get<ListTransferViewModel> { parametersOf({ isLibraryTransferOpen = false }) }
    } else null
    val accountVm = desktopViewModel { koin.get<AccountViewModel>() }
    val homeGrid = rememberLazyGridState()
    val searchGrid = rememberLazyGridState()

    LaunchedEffect(controller.section, recording) {
        if (recording) log.record(controller.section.name) else log.clear()
    }
    DesktopScaffold(
        appTheme = options.palette,
        backgroundStyle = options.backgroundStyle(),
        modifier = Modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            if (event.key == Key.Escape && isLibraryTransferOpen) {
                transferVm?.setEvent(ListTransferState.Event.BackClicked)
                return@onPreviewKeyEvent true
            }
            if (event.key == Key.Escape && !controller.isSitePagesOpen && (controller.currentDetails != null || controller.isFaqOpen || controller.isGlossaryOpen || controller.isMySubscriptionsOpen || controller.isAccountNotificationsOpen || controller.isUserSearchOpen || controller.openUserProfileId != null || controller.openUserProfileNickname != null || controller.openFriendsUserId != null || controller.isPasswordResetOpen || controller.isProfileEditOpen || controller.isRegistrationOpen || controller.isLocalAuthOpen || controller.isSettingsHomeBlocksOpen || controller.isSettingsDetailsSectionsOpen || controller.isSettingsLibraryTabOrderOpen || controller.openUpdate != null || controller.openError != null || controller.isDialogsOpen || controller.openChat != null || controller.isHomeRecommendationsOpen || controller.isSiteLinkInputOpen || controller.openSiteLinkSlug != null || controller.openSubscriptionsAnimeId != null || controller.openViewingOrderAnimeId != null || controller.openSimilarAnimeId != null || controller.openRelation != null || controller.openDetailsAuxiliary != null || controller.openCollectionId != null || controller.isCollectionsCatalogOpen || controller.openReviewDetailsId != null || controller.isPostsOpen || controller.openPostId != null || controller.openBloggerVideos != null || controller.openBloggerId != null || controller.openBloggerVideoId != null || controller.openScreenshotsAnimeId != null)) {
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
                themeOverride = mainOptions?.seasonalThemeOverride,
                seasonal = seasonal,
                section = controller.section,
                expanded = expanded,
                theme = options.theme,
                select = controller::selectSection,
                toggle = { controller.toggleSidebar(expanded) },
                changeTheme = window::changeTheme,
            )
        },
    ) { wide ->
        SnackbarHost(alerts, Modifier.align(Alignment.BottomCenter).zIndex(1f))
        val details = controller.currentDetails
        val homeOnTop = controller.section == Section.Home && controller.backStack.size == 1 &&
            controller.appBackStack.isEmpty()
        if (controller.section != Section.Player && (controller.isDetailsOnTop || homeOnTop)) {
            val season = seasonalAnnouncementKey(System.currentTimeMillis()).takeIf {
                seasonal && mainOptions != null && mainOptions?.seasonalAnnouncedKey != it
            }
            DesktopGuide(window, details != null, season, Modifier.align(Alignment.BottomEnd).zIndex(2f))
        }
        when {
            controller.openChat != null -> ChatRoute(controller, koin)
            controller.isDialogsOpen -> DialogsRoute(controller, koin)
            controller.openUpdate != null -> UpdateRoute(controller, koin)
            controller.openError != null -> ErrorRoute(controller, koin)
            controller.isSettingsHomeBlocksOpen || controller.isSettingsDetailsSectionsOpen || controller.isSettingsLibraryTabOrderOpen -> SettingsStructureRoute(controller, koin)
            controller.openSiteLinkSlug != null -> SiteLinkSlugRoute(controller, koin)
            controller.isSiteLinkInputOpen -> SiteLinkInputRoute(controller)
            controller.isUserSearchOpen -> UserSearchRoute(koin)
            controller.isLocalAuthOpen -> LocalAuthRoute(koin)
            controller.isRegistrationOpen -> RegistrationRoute(koin)
            controller.isProfileEditOpen -> ProfileEditRoute(koin)
            controller.isPasswordResetOpen -> PasswordResetRoute(koin)
            controller.openFriendsUserId != null -> FriendsUserRoute(controller, koin)
            controller.openUserProfileId != null -> UserProfileRoute(controller, koin)
            controller.openUserProfileNickname != null -> UserProfileNicknameRoute(controller, koin)
            controller.isAccountNotificationsOpen -> AccountNotificationsRoute(koin)
            controller.openBloggerVideoId != null -> BloggerVideoRoute(controller, koin)
            controller.openBloggerId != null -> BloggerRoute(controller, koin)
            controller.openBloggerVideos != null -> BloggerVideosRoute(controller, koin)
            controller.openPostId != null -> PostRoute(controller, koin)
            controller.isPostsOpen -> PostsRoute(controller, koin)
            controller.openReviewDetailsId != null -> ReviewDetailsRoute(controller, koin)
            controller.openCollectionId != null -> CollectionRoute(controller, koin)
            controller.isCollectionsCatalogOpen || controller.isCollectionsRoot -> CollectionsRoute(koin)
            controller.openDetailsAuxiliary != null -> DetailsAuxiliaryRoute(controller, koin)
            controller.openRelation != null -> RelationRoute(controller, koin)
            controller.openSimilarAnimeId != null -> SimilarAnimeRoute(controller, koin)
            controller.isHomeRecommendationsOpen -> HomeRecommendationsRoute(koin, options.cardSize)
            controller.openViewingOrderAnimeId != null -> ViewingOrderAnimeRoute(controller, koin)
            controller.openSubscriptionsAnimeId != null -> SubscriptionsAnimeRoute(controller, koin)
            controller.isMySubscriptionsOpen -> MySubscriptionsRoute(koin)
            controller.isSitePagesOpen -> SitePagesRoute(koin)
            controller.isGlossaryOpen -> GlossaryRoute(koin)
            controller.isFaqOpen -> FaqRoute(koin)
            controller.openScreenshotsAnimeId != null -> ScreenshotsAnimeRoute(controller, koin)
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

            details != null -> DetailsRoute(controller, koin, details, transfers, wide)
            controller.isCommunityRoot -> CommunityRootRoute(koin)
            controller.section == Section.WatchLater -> WatchLaterRoute(koin)
            controller.section == Section.Account -> AccountRoute(controller, koin, accountVm)
            controller.section == Section.Library || controller.section == Section.History -> {
                LaunchedEffect(controller.section) {
                    if (controller.section == Section.History) {
                        libraryVm.setEvent(LibraryState.Event.TabSelected(LibraryTab.HISTORY))
                    }
                    libraryVm.setEvent(LibraryState.Event.ScreenResumed)
                }
                if (isLibraryTransferOpen && transferVm != null) {
                    val transferState by transferVm.state.collectAsState()
                    ListTransferDesktopScreen(
                        state = transferState,
                        effect = transferVm.effect,
                        onEvent = transferVm::setEvent,
                    )
                } else {
                    val state by libraryVm.state.collectAsState()
                    LibraryDesktopScreen(
                        state = state,
                        effect = libraryVm.effect,
                        onEvent = libraryVm::setEvent,
                        cardSize = options.cardSize,
                        onOpenAnime = { animeId, title, posterUrl, _ ->
                            controller.openDetails(DesktopAnimeDestination(id = animeId, title = title, posterUrl = posterUrl))
                        },
                        onOpenListTransfer = { isLibraryTransferOpen = true },
                    )
                }
            }

            controller.section == Section.Settings -> key(window) {
                val presenter = desktopViewModel { koin.get<ClientSettingsViewModel>() }
                LaunchedEffect(options) { presenter.sync(options) }
                val state by presenter.state.collectAsState()
                val context = LocalPlatformContext.current
                SettingsDesktopScreen(
                    preferences = desktopViewModel { koin.get<DesktopPreferencesViewModel>() },
                    saveLog = log::save,
                    cacheSize = {
                        val loader = SingletonImageLoader.get(context)
                        withContext(Dispatchers.IO) {
                            val disk = loader.diskCache?.size ?: 0L
                            val ram = loader.memoryCache?.size ?: 0L
                            "RAM ${ram / 1024} KiB · SSD ${disk / 1024} KiB"
                        }
                    },
                    shareDiagnostics = { DesktopFileDialog.shareFile(log.shareUri()) },
                    clearCaches = {
                        val loader = SingletonImageLoader.get(context)
                        koin.get<StorageCleanup>().purgeAllCaches()
                        loader.memoryCache?.clear()
                        withContext(Dispatchers.IO) { loader.diskCache?.clear() }
                    },
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                    onHomeBlocks = { controller.navigate(SettingsHomeBlocksDestination) },
                    onDetailsSections = { controller.navigate(SettingsDetailsSectionsDestination) },
                    onLibraryTabOrder = { controller.navigate(SettingsLibraryTabOrderDestination) },
                    onUpdate = { controller.navigate(UpdateDestination(version = "", apkUrl = "", changelog = "")) },
                )
            }

            controller.section == Section.Downloads -> DownloadsRoute(controller, koin, transfers)
            controller.section == Section.Schedule -> ScheduleRoute(koin)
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
                    onOpenSiteLink = { controller.navigate(DesktopNavKey.SiteLinkInput) },
                    onOpenReviews = { controller.openReviews() },
                    onOpenPosts = { controller.navigate(DesktopNavKey.Posts) },
                    onOpenBloggers = { controller.navigate(DesktopNavKey.BloggerVideos()) },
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

    DesktopWindows(controller, koin)
}
