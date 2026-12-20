package su.afk.yummy.tv.feature.details.desktop.navigator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopWideWindow
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.IDesktopDetailsEntry
import su.afk.yummy.tv.feature.details.desktop.DesktopSiteLinkInputScreen
import su.afk.yummy.tv.feature.details.desktop.DesktopSiteLinkResolvingScreen
import su.afk.yummy.tv.feature.details.desktop.DetailsAuxiliaryDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.DetailsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.EpisodeDubbingsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.RatingAuxiliaryDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.RelationDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.ScreenshotsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.SimilarDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.SubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.details.desktop.ViewingOrderDesktopScreen
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeListHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeMeta
import su.afk.yummy.tv.feature.details.mapper.completedEpisodes
import su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind
import su.afk.yummy.tv.feature.details.navigator.DetailsCollectionsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodeDubbingsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodesDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsFullDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsRatingDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsScreenshotsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSimilarDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkInputDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSubscriptionsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailersDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsViewingOrderDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.handler.DesktopDownloadHandler

class DetailsDesktopNavRegistrar : IDesktopDetailsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<DetailsDestination> { dest ->
                DetailsEntryBody(
                    nav = nav,
                    animeId = dest.animeId,
                    fromRandom = dest.fromRandom,
                    showEpisodes = false,
                    pendingEpisode = null,
                )
            }
            entry<DetailsEpisodesDestination> { dest ->
                DetailsEntryBody(
                    nav = nav,
                    animeId = dest.animeId,
                    fromRandom = false,
                    showEpisodes = true,
                    pendingEpisode = dest.pendingEpisode,
                )
            }
            entry<DetailsFullDestination> { dest ->
                AuxiliaryDetailsBody(animeId = dest.animeId, kind = DetailsAuxiliaryKind.FULL)
            }
            entry<DetailsTrailersDestination> { dest ->
                AuxiliaryDetailsBody(animeId = dest.animeId, kind = DetailsAuxiliaryKind.TRAILERS)
            }
            entry<DetailsCollectionsDestination> { dest ->
                AuxiliaryDetailsBody(animeId = dest.animeId, kind = DetailsAuxiliaryKind.COLLECTIONS)
            }
            entry<DetailsEpisodeDubbingsDestination> { dest ->
                val presenter = appViewModel<EpisodeDubbingsViewModel, EpisodeDubbingsViewModel.Factory>(
                    key = "dubbings-${dest.animeId}-${dest.episode}",
                    creationCallback = { it.create(dest.animeId, dest.episode) },
                )
                val state by presenter.state.collectAsState()
                EpisodeDubbingsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<DetailsRatingDestination> { dest ->
                val presenter = appViewModel<RatingViewModel, RatingViewModel.Factory>(
                    key = "rating-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                RatingAuxiliaryDesktopScreen(
                    title = "",
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
            entry<DetailsSubscriptionsDestination> { dest ->
                val presenter = appViewModel<SubscriptionsViewModel, SubscriptionsViewModel.Factory>(
                    key = "subscriptions-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                SubscriptionsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<DetailsSimilarDestination> { dest ->
                val presenter = appViewModel<SimilarViewModel, SimilarViewModel.Factory>(
                    key = "similar-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                SimilarDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
            }
            entry<DetailsViewingOrderDestination> { dest ->
                val presenter = appViewModel<ViewingOrderViewModel, ViewingOrderViewModel.Factory>(
                    key = "viewing-order-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                ViewingOrderDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<DetailsScreenshotsDestination> { dest ->
                val presenter = appViewModel<ScreenshotsViewModel, ScreenshotsViewModel.Factory>(
                    key = "screenshots-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                ScreenshotsDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<DetailsRelationDestination> { dest ->
                val presenter = appViewModel<RelationViewModel, RelationViewModel.Factory>(
                    key = "relation-${dest.kind}-${dest.id}",
                    creationCallback = { it.create(dest.kind, dest.id, dest.url) },
                )
                val state by presenter.state.collectAsState()
                RelationDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<DetailsSiteLinkDestination> { dest ->
                val presenter = appViewModel<DetailsSiteLinkViewModel, DetailsSiteLinkViewModel.Factory>(
                    key = "sitelink-${dest.slug}",
                    creationCallback = { it.create(dest.slug) },
                )
                LaunchedEffect(presenter) { presenter.setEvent(DetailsSiteLinkState.Event.ScreenShown) }
                val state by presenter.state.collectAsState()
                DesktopSiteLinkResolvingScreen(state = state, onEvent = presenter::setEvent)
            }
            entry<DetailsSiteLinkInputDestination> {
                DesktopSiteLinkInputScreen(
                    onBack = nav::back,
                    onOpen = { slug -> nav.navigate(DetailsSiteLinkDestination(slug)) },
                )
            }
        }
}

@Composable
private fun AuxiliaryDetailsBody(animeId: Int, kind: DetailsAuxiliaryKind) {
    val presenter = appViewModel<DetailsViewModel, DetailsViewModel.Factory>(
        key = "details-aux-$animeId-${kind.name}",
        creationCallback = { it.create(animeId, false) },
    )
    val state by presenter.state.collectAsState()
    DetailsAuxiliaryDesktopScreen(
        kind = kind,
        state = state,
        episode = null,
        onEvent = presenter::setEvent,
    )
}

@Composable
private fun DetailsEntryBody(
    nav: INavigationManager,
    animeId: Int,
    fromRandom: Boolean,
    showEpisodes: Boolean,
    pendingEpisode: String?,
) {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    val wide = LocalDesktopWideWindow.current
    val presenter = appViewModel<DetailsViewModel, DetailsViewModel.Factory>(
        key = "details-$animeId-$fromRandom",
        creationCallback = { it.create(animeId, fromRandom) },
    )
    val state by presenter.state.collectAsState()
    val actions = remember(koin) { koin.get<EpisodeListHandler>() }
    val transfers = remember(koin) { koin.get<DesktopDownloadHandler>() }
    val playerNavigator = remember(koin) { koin.get<IPlayerNavigator>() }
    val later by remember(animeId) { actions.observeWatchLater(animeId) }.collectAsState(initial = emptySet())
    val info by produceState<Map<String, AnimeEpisodeInfo>>(emptyMap(), animeId) {
        value = actions.episodeInfo(animeId)
    }
    val preset by remember(animeId) { transfers.source(animeId) }.collectAsState(null)
    val queue by transfers.downloadTasks.collectAsState()
    val showFlags by actions.showEpisodeFlags.collectAsState(false)
    val flags = if (showFlags) {
        remember(animeId) { actions.observeFlags(animeId) }.collectAsState(emptyMap()).value
    } else {
        emptyMap()
    }
    DetailsDesktopScreen(
        episodeFlags = flags,
        selectedSource = preset,
        onClearSource = { transfers.clearSource(animeId) },
        heights = transfers::heights,
        deleteFile = transfers::delete,
        completedEpisodes = remember(queue, state.videosState, animeId) {
            queue.completedEpisodes(animeId, (state.videosState as? VideosUiState.Content)?.videos.orEmpty())
        },
        playFile = { id ->
            transfers.open(id)?.let { uri ->
                nav.navigate(playerNavigator.getLocalFilePlayerDest(uri, state.details?.title.orEmpty()))
            }
        },
        onOpenDownloads = { nav.switchRoot(RootTab.DOWNLOADS) },
        episodeInfo = info,
        watchLater = later,
        onRemoveLater = { actions.removeWatchLater(animeId, it) },
        onWatchedThrough = { video, videos, watched ->
            actions.setWatchedThrough(
                animeId, video, videos, state.watchProgress, watched,
                EpisodeMeta(state.details?.title.orEmpty(), state.details?.poster?.big.orEmpty()),
                state.isSignedIn,
            )
        },
        onToggleWatched = { video, group, progress ->
            actions.toggle(
                animeId,
                video,
                group,
                progress,
                EpisodeMeta(
                    animeTitle = state.details?.title.orEmpty(),
                    posterUrl = state.details?.poster?.big.orEmpty(),
                ),
                state.isSignedIn,
            )
        },
        state = state,
        effect = presenter.effect,
        onEvent = presenter::setEvent,
        wide = wide,
        fallbackTitle = state.details?.title.orEmpty(),
        fallbackPoster = state.details?.poster?.big,
        showEpisodes = showEpisodes,
        pendingEpisode = pendingEpisode,
        onAddWatchLater = { video ->
            actions.addWatchLater(
                animeId = animeId,
                episode = video.episode,
                animeTitle = state.details?.title.orEmpty(),
                posterUrl = state.details?.poster?.big.orEmpty(),
                screenshotUrl = "",
            )
        },
        onPlayVideo = { video ->
            val actual = state.details
            nav.navigate(
                playerNavigator.getPlayerDest(
                    iframeUrl = video.iframeUrl,
                    animeTitle = actual?.title.orEmpty(),
                    episode = video.episode,
                    playerName = video.player,
                    dubbing = video.dubbing,
                    selectedVideoId = video.id,
                    selectedPlayerId = video.playerId,
                    animeId = animeId,
                    posterUrl = (actual?.poster?.big ?: actual?.poster?.medium ?: actual?.poster?.small).orEmpty(),
                    resumeFromMs = 0L,
                ),
            )
        },
        onDownloadVideo = { video, maxHeight ->
            transfers.enqueueEpisode(
                player = video.player,
                maxHeight = maxHeight,
                animeId = animeId,
                dubbing = video.dubbing,
                title = state.details?.title.orEmpty(),
                episode = video.episode,
                url = video.iframeUrl,
            )
            nav.switchRoot(RootTab.DOWNLOADS)
        },
    )
}
