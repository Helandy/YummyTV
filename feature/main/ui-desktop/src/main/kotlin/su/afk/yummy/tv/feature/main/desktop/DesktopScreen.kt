package su.afk.yummy.tv.feature.main.desktop

import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopEpisodeNoticeHandler
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import kotlinx.coroutines.Dispatchers
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import org.koin.core.qualifier.named
import coil3.compose.LocalPlatformContext
import coil3.SingletonImageLoader
import su.afk.yummy.tv.feature.community.CommunityViewModel
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserViewModel
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeMeta
import su.afk.yummy.tv.feature.details.episodes.handler.DesktopEpisodeActions
import su.afk.yummy.tv.domain.watchlater.usecase.RemoveWatchLaterEpisodeUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterEpisodesUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeInfoUseCase
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import androidx.compose.runtime.produceState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.designsystem.desktop.DesktopScaffold
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_comments
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.feature.glossary.GlossaryViewModel
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination
import su.afk.yummy.tv.feature.main.desktop.view.GlossaryDesktopScreen
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.main.desktop.view.DesktopSiteLinkInputScreen
import su.afk.yummy.tv.feature.main.desktop.view.DesktopSiteLinkResolvingScreen
import su.afk.yummy.tv.feature.details.desktop.RelationDesktopScreen
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.desktop.SimilarDesktopScreen
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.desktop.ViewingOrderDesktopScreen
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.desktop.SubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.account.navigator.UserSearchDestination
import su.afk.yummy.tv.feature.account.navigator.LocalAuthDestination
import su.afk.yummy.tv.feature.account.navigator.FriendsDestination
import su.afk.yummy.tv.feature.account.friends.FriendsViewModel
import su.afk.yummy.tv.feature.account.friends.FriendsState
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetViewModel
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetState
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditViewModel
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState
import su.afk.yummy.tv.feature.account.registration.RegistrationViewModel
import su.afk.yummy.tv.feature.account.registration.RegistrationState
import su.afk.yummy.tv.feature.account.desktop.RegistrationDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.ProfileEditDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.PasswordResetDesktopScreen
import su.afk.yummy.tv.feature.account.usersearch.UserSearchViewModel
import su.afk.yummy.tv.feature.account.usersearch.UserSearchState
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverState
import su.afk.yummy.tv.feature.account.desktop.UserSearchDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.UserProfileDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.UserProfileResolverDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.FriendsDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.MySubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsState
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.notifications.NotificationsViewModel
import su.afk.yummy.tv.feature.account.desktop.AccountNotificationsDesktopScreen
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthState
import su.afk.yummy.tv.feature.account.desktop.LocalAuthDesktopScreen
import su.afk.yummy.tv.feature.account.desktop.AccountDesktopScreen
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.desktop.CatalogSearchDesktopScreen
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.community.desktop.CommentsDesktopScreen
import su.afk.yummy.tv.feature.community.desktop.ReviewsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.DetailsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.DetailsAuxiliaryDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.ScreenshotsDesktopScreen
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.main.desktop.view.CollectionDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.CommunityDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.CollectionsCatalogDesktopScreen
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.desktop.EpisodeDubbingsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.RatingAuxiliaryDesktopScreen
import su.afk.yummy.tv.feature.faq.FaqViewModel
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel
import su.afk.yummy.tv.feature.home.desktop.HomeRecommendationsDesktopScreen
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.desktop.HomeDesktopScreen
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.desktop.LibraryDesktopScreen
import su.afk.yummy.tv.feature.library.desktop.ListTransferDesktopScreen
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.transfer.createDesktopListTransferViewModel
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
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsState
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListState
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState
import su.afk.yummy.tv.feature.main.desktop.view.BloggerDetailsDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.BloggerVideoDetailsDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.BloggerVideosListDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.PostDetailsDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.PostsListDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.ReviewDetailsDesktopScreen
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.desktop.ScheduleDesktopScreen
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.desktop.SettingsDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureKind
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.main.desktop.view.UpdateDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.ErrorDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.DialogsDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.ChatDesktopScreen
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel
import su.afk.yummy.tv.feature.videodownload.desktop.DownloadsDesktopScreen

@Composable
fun DesktopScreen(koin: Koin) {
    var isLibraryTransferOpen by remember { mutableStateOf(false) }
    val window = desktopViewModel { koin.get<DesktopWindowViewModel>() }
    val engine = remember(koin) { koin.get<PlaybackEngine>() }
    val account = remember(koin) { koin.get<YaniAccountSettingsStore>() }
    val accountOwner = remember(account) { AtomicInteger(0) }
    LaunchedEffect(account) {
        account.yaniUserId.collect { accountOwner.set(it) }
    }
    val options by window.options.collectAsState()
    val preferences = remember(koin) { koin.get<SettingsStore>() }
    val seasonal by preferences.seasonalDecorationsEnabled.collectAsState(false)
    val recording by preferences.appLogRecordingEnabled.collectAsState(false)
    val log = remember { DesktopSectionLog() }
    val pushes = remember(koin) { koin.get<EpisodePushSettingsStore>() }
    val owner by account.yaniUserId.collectAsState(-1)
    val alerts = remember(owner) { SnackbarHostState() }
    LaunchedEffect(owner) {
        if (owner >= 0) koin.get<DesktopEpisodeNoticeHandler>().notices(owner).collect {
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
    val catalogVm = desktopViewModel { koin.get<CatalogViewModel>() }
    val libraryVm = desktopViewModel { koin.get<LibraryViewModel>() }
    val transferVm = if (isLibraryTransferOpen) desktopViewModel {
        createDesktopListTransferViewModel(
            errorHandler = koin.get(),
            retryStorage = koin.get(),
            back = { isLibraryTransferOpen = false },
            observeAccountSession = koin.get(),
            parseExternalAnimeList = koin.get(),
            importAnimeList = koin.get(),
            exportAnimeList = koin.get(),
            saveExportedAnimeList = koin.get(),
            shareExportedAnimeList = koin.get(),
            analytics = koin.get(),
        )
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
        when {
            controller.openChat != null -> {
                val route = checkNotNull(controller.openChat)
                key(route, koin) {
                    val presenter = desktopViewModel { koin.get<ChatViewModel.Factory>().create(route.userId, route.nickname, route.avatarUrl) }
                    val state by presenter.state.collectAsState()
                    ChatDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.isDialogsOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<DialogsViewModel>() }
                val state by presenter.state.collectAsState()
                DialogsDesktopScreen(
                    state = state,
                    onEvent = presenter::setEvent,
                    onChat = { userId, nickname, avatarUrl ->
                        controller.navigate(DesktopNavKey.Chat(userId, nickname, avatarUrl))
                    },
                )
            }
            controller.openUpdate != null -> UpdateDesktopScreen(
                destination = checkNotNull(controller.openUpdate),
                version = koin.get(named("appVersionName")),
                history = remember(koin) { koin.get<GetAppReleaseHistoryUseCase>() },
                beta = preferences.betaUpdatesEnabled.collectAsState(false).value,
                onBack = controller::navigateBack,
            )
            controller.openError != null -> {
                val error = checkNotNull(controller.openError)
                val retryAction: (() -> Unit)? = error.retryKey?.let { retryKey ->
                    {
                        controller.navigateBack()
                        koin.get<RetryStorage>().consume(retryKey)?.invoke()
                    }
                }
                ErrorDesktopScreen(
                    error = error,
                    onBack = controller::navigateBack,
                    onRetry = retryAction,
                )
            }
            controller.isSettingsHomeBlocksOpen || controller.isSettingsDetailsSectionsOpen || controller.isSettingsLibraryTabOrderOpen -> {
                val routeKind = when {
                    controller.isSettingsHomeBlocksOpen -> SettingsStructureKind.HOME_BLOCKS
                    controller.isSettingsDetailsSectionsOpen -> SettingsStructureKind.DETAILS_SECTIONS
                    else -> SettingsStructureKind.LIBRARY_TAB_ORDER
                }
                SettingsStructureDesktopScreen(
                    kind = routeKind,
                    settings = koin.get<SettingsStore>(),
                    onBack = controller::navigateBack,
                )
            }
            controller.openSiteLinkSlug != null -> {
                val slug = checkNotNull(controller.openSiteLinkSlug)
                key(slug, koin) {
                    val presenter = desktopViewModel { koin.get<DetailsSiteLinkViewModel.Factory>().create(slug) }
                    LaunchedEffect(presenter) { presenter.setEvent(su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState.Event.ScreenShown) }
                    val linkState by presenter.state.collectAsState()
                    DesktopSiteLinkResolvingScreen(state = linkState, onEvent = presenter::setEvent)
                }
            }
            controller.isSiteLinkInputOpen -> DesktopSiteLinkInputScreen(
                onBack = controller::navigateBack,
                onOpen = { slug -> controller.navigate(DetailsSiteLinkDestination(slug)) },
            )
            controller.isUserSearchOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<UserSearchViewModel>() }
                val state by presenter.state.collectAsState()
                UserSearchDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            controller.isLocalAuthOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<LocalAuthViewModel>() }
                val state by presenter.state.collectAsState()
                LocalAuthDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            controller.isRegistrationOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<RegistrationViewModel>() }
                val state by presenter.state.collectAsState()
                RegistrationDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            controller.isProfileEditOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<ProfileEditViewModel>() }
                val state by presenter.state.collectAsState()
                ProfileEditDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            controller.isPasswordResetOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<PasswordResetViewModel>() }
                val state by presenter.state.collectAsState()
                PasswordResetDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            controller.openFriendsUserId != null -> {
                val userId = checkNotNull(controller.openFriendsUserId)
                key(userId, koin) {
                    val presenter = desktopViewModel { koin.get<FriendsViewModel.Factory>().create(userId) }
                    val state by presenter.state.collectAsState()
                    FriendsDesktopScreen(state = state, onEvent = presenter::setEvent)
                }
            }
            controller.openUserProfileId != null -> {
                val userId = checkNotNull(controller.openUserProfileId)
                key(userId, koin) {
                    val presenter = desktopViewModel { koin.get<UserProfileViewModel.Factory>().create(userId) }
                    val state by presenter.state.collectAsState()
                    UserProfileDesktopScreen(state = state, onEvent = presenter::setEvent, onOpenFriends = { id -> controller.navigate(FriendsDestination(id)) })
                }
            }
            controller.openUserProfileNickname != null -> {
                val nickname = checkNotNull(controller.openUserProfileNickname)
                key(nickname, koin) {
                    val presenter = desktopViewModel { koin.get<UserProfileResolverViewModel.Factory>().create(nickname) }
                    val state by presenter.state.collectAsState()
                    UserProfileResolverDesktopScreen(state = state, onEvent = presenter::setEvent)
                }
            }
            controller.isAccountNotificationsOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<NotificationsViewModel>() }
                val state by presenter.state.collectAsState()
                AccountNotificationsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            controller.openBloggerVideoId != null -> {
                val videoId = checkNotNull(controller.openBloggerVideoId)
                key(videoId, koin) {
                    val presenter = desktopViewModel { koin.get<BloggerVideoDetailsViewModel.Factory>().create(videoId) }
                    val state by presenter.state.collectAsState()
                    BloggerVideoDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.openBloggerId != null -> {
                val bloggerId = checkNotNull(controller.openBloggerId)
                key(bloggerId, koin) {
                    val presenter = desktopViewModel { koin.get<BloggerDetailsViewModel.Factory>().create(bloggerId) }
                    val state by presenter.state.collectAsState()
                    BloggerDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.openBloggerVideos != null -> {
                val route = checkNotNull(controller.openBloggerVideos)
                key(route.animeId, koin) {
                    val presenter = desktopViewModel { koin.get<BloggerVideosListViewModel.Factory>().create(route.animeId) }
                    val state by presenter.state.collectAsState()
                    BloggerVideosListDesktopScreen(state = state, onEvent = presenter::setEvent)
                }
            }
            controller.openPostId != null -> {
                val postId = checkNotNull(controller.openPostId)
                key(postId, koin) {
                    val presenter = desktopViewModel { koin.get<PostDetailsViewModel.Factory>().create(postId) }
                    val state by presenter.state.collectAsState()
                    PostDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.isPostsOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<PostsListViewModel>() }
                val state by presenter.state.collectAsState()
                PostsListDesktopScreen(state = state, onEvent = presenter::setEvent, onBack = controller::navigateBack)
            }
            controller.openReviewDetailsId != null -> {
                val reviewId = checkNotNull(controller.openReviewDetailsId)
                key(reviewId, koin) {
                    val presenter = desktopViewModel { koin.get<ReviewDetailsViewModel.Factory>().create(reviewId) }
                    val state by presenter.state.collectAsState()
                    ReviewDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.openCollectionId != null -> {
                val collectionId = checkNotNull(controller.openCollectionId)
                key(collectionId, koin) {
                    val presenter = desktopViewModel { koin.get<CollectionViewModel.Factory>().create(collectionId) }
                    val state by presenter.state.collectAsState()
                    CollectionDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.isCollectionsCatalogOpen || controller.isCollectionsRoot -> key(koin) {
                val presenter = desktopViewModel { koin.get<CollectionsCatalogViewModel>() }
                val state by presenter.state.collectAsState()
                CollectionsCatalogDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            controller.openDetailsAuxiliary != null -> {
                val route = checkNotNull(controller.openDetailsAuxiliary)
                key(route, koin) {
                    if (route.kind == su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind.EPISODE_DUBBINGS) {
                        val presenter = desktopViewModel {
                            koin.get<EpisodeDubbingsViewModel.Factory>().create(route.animeId, route.episode.orEmpty())
                        }
                        val dubbingsState by presenter.state.collectAsState()
                        EpisodeDubbingsDesktopScreen(state = dubbingsState, onEvent = presenter::setEvent)
                    } else if (route.kind == su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind.RATING) {
                        val presenter = desktopViewModel { koin.get<RatingViewModel.Factory>().create(route.animeId) }
                        val ratingState by presenter.state.collectAsState()
                        val title = controller.currentDetails?.title.orEmpty()
                        RatingAuxiliaryDesktopScreen(title = title, state = ratingState, effect = presenter.effect, onEvent = presenter::setEvent)
                    } else {
                        val presenter = desktopViewModel { koin.get<DetailsViewModel.Factory>().create(route.animeId, false) }
                        val detailState by presenter.state.collectAsState()
                        DetailsAuxiliaryDesktopScreen(
                            kind = route.kind,
                            state = detailState,
                            episode = route.episode,
                            onEvent = presenter::setEvent,
                        )
                    }
                }
            }
            controller.openRelation != null -> {
                val route = checkNotNull(controller.openRelation)
                key(route, koin) {
                    val presenter = desktopViewModel { koin.get<RelationViewModel.Factory>().create(route.kind, route.id, route.url) }
                    val relationState by presenter.state.collectAsState()
                    RelationDesktopScreen(state = relationState, onEvent = presenter::setEvent)
                }
            }
            controller.openSimilarAnimeId != null -> {
                val animeId = checkNotNull(controller.openSimilarAnimeId)
                key(animeId, koin) {
                    val presenter = desktopViewModel { koin.get<SimilarViewModel.Factory>().create(animeId) }
                    val similarState by presenter.state.collectAsState()
                    SimilarDesktopScreen(state = similarState, effect = presenter.effect, onEvent = presenter::setEvent)
                }
            }
            controller.isHomeRecommendationsOpen -> key(koin) {
                val presenter = desktopViewModel { koin.get<HomeRecommendationsViewModel>() }
                val recommendationsState by presenter.state.collectAsState()
                HomeRecommendationsDesktopScreen(
                    state = recommendationsState,
                    onEvent = presenter::setEvent,
                    cardSize = options.cardSize,
                )
            }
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
            controller.isGlossaryOpen -> key(koin) {
                val presenter = desktopViewModel {
                    GlossaryViewModel(errorHandler = koin.get(), retryStorage = koin.get(), back = controller::navigateBack)
                }
                val glossaryState by presenter.state.collectAsState()
                GlossaryDesktopScreen(state = glossaryState, onEvent = presenter::setEvent)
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
                val later by remember(details.id) {
                    koin.get<ObserveWatchLaterEpisodesUseCase>()(details.id)
                }.collectAsState(initial = emptySet())
                val info by produceState<Map<String, AnimeEpisodeInfo>>(emptyMap(), details.id) {
                    value = runSuspendCatching { koin.get<GetAnimeEpisodeInfoUseCase>()(details.id) }.getOrDefault(emptyMap())
                }
                val preset by remember(details.id) { preferences.videoDownloadPreset(details.id) }.collectAsState(null)
                val queue by window.downloadTasks.collectAsState()
                val actionScope = rememberCoroutineScope()
                DetailsDesktopScreen(
                    selectedSource = preset,
                    onClearSource = { actionScope.launch { preferences.setVideoDownloadPreset(details.id, null) } },
                    completedEpisodes = queue.filter { it.animeId == details.id && it.status == DownloadStatus.Done }
                        .map { it.episode.episodeGroupKey() to it.dubbing }.toSet(),
                    onOpenDownloads = { controller.selectSection(Section.Downloads) },
                    episodeInfo = info,
                    watchLater = later,
                    onRemoveLater = { koin.get<RemoveWatchLaterEpisodeUseCase>()(details.id, it) },
                    onToggleWatched = { video, group, progress ->
                        koin.get<DesktopEpisodeActions>().toggle(
                            details.id, video, group, progress,
                            EpisodeMeta(state.details?.title ?: details.title, state.details?.poster?.big ?: details.posterUrl.orEmpty()),
                            state.isSignedIn,
                        )
                    },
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
                    onDownloadVideo = { video, maxHeight ->
                        window.rememberSource(details.id, video.dubbing, video.player)
                        window.enqueueEpisode(
                            maxHeight = maxHeight,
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

            controller.isCommunityRoot -> key(koin) {
                val presenter = desktopViewModel { koin.get<CommunityViewModel>() }
                val state by presenter.state.collectAsState()
                CommunityDesktopScreen(state, presenter::setEvent)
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
                val picker = desktopViewModel { koin.get<AccountChooserViewModel>() }
                val chooser by picker.state.collectAsState()
                LaunchedEffect(picker) { picker.setEvent(AccountChooserState.Event.Start(false)) }
                val adding = chooser.phase == AccountChooserState.State.Phase.SIGN_IN
                val current = if (adding) desktopViewModel { koin.get<AccountViewModel>() } else accountVm
                val state by current.state.collectAsState()
                DisposableEffect(current) {
                    onDispose { current.setEvent(AccountState.Event.StopLocalAuthServerSelected) }
                }
                LaunchedEffect(current, state.signInCompleted) {
                    if (adding && state.signInCompleted) picker.setEvent(AccountChooserState.Event.SignInCompleted)
                }
                AccountDesktopScreen(
                    chooser = chooser,
                    onChooser = picker::setEvent,
                    state = if (adding) state.copy(isSignedIn = false, profileSummary = null, stats = null) else state,
                    effect = current.effect,
                    onEvent = current::setEvent,
                    onSubscriptions = { controller.navigate(MySubscriptionsDestination) },
                    onGlossary = { controller.navigate(GlossaryDestination) },
                    onUserSearch = { controller.navigate(UserSearchDestination) },
                    onLocalAuth = { controller.navigate(LocalAuthDestination) },
                )
            }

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
                    preferences = preferences,
                    pushes = pushes,
                    saveLog = log::save,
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

            controller.section == Section.Downloads -> key(koin) {
                val downloadsScope = rememberCoroutineScope()
                val presenter = desktopViewModel {
                    koin.get<DownloadQueueViewModel<String, DownloadTask>> { parametersOf(downloadsScope) }
                }
                val state by presenter.state.collectAsState()
                DownloadsDesktopScreen(
                    onExport = window::exportDownloads,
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

    controller.openReviewsDestination?.let { destination ->
        key(destination, koin) {
            val vm = desktopViewModel {
                koin.get<ReviewsListViewModel.Factory>().create(destination.animeId)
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
