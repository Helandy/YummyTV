package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.key
import org.koin.core.Koin
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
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
import su.afk.yummy.tv.feature.details.episodes.handler.DesktopEpisodeActions
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeMeta
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.home.desktop.HomeRecommendationsDesktopScreen
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.videodownload.DesktopDownloadsViewModel

@Composable
internal fun SiteLinkSlugRoute(controller: DesktopAppController, koin: Koin) {
    val slug = checkNotNull(controller.openSiteLinkSlug)
    key(slug, koin) {
        val presenter = desktopViewModel { koin.get<DetailsSiteLinkViewModel.Factory>().create(slug) }
        LaunchedEffect(presenter) { presenter.setEvent(su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState.Event.ScreenShown) }
        val linkState by presenter.state.collectAsState()
        DesktopSiteLinkResolvingScreen(state = linkState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun SiteLinkInputRoute(controller: DesktopAppController) {
    DesktopSiteLinkInputScreen(
        onBack = controller::navigateBack,
        onOpen = { slug -> controller.navigate(DetailsSiteLinkDestination(slug)) },
    )
}

@Composable
internal fun DetailsAuxiliaryRoute(controller: DesktopAppController, koin: Koin) {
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

@Composable
internal fun RelationRoute(controller: DesktopAppController, koin: Koin) {
    val route = checkNotNull(controller.openRelation)
    key(route, koin) {
        val presenter = desktopViewModel { koin.get<RelationViewModel.Factory>().create(route.kind, route.id, route.url) }
        val relationState by presenter.state.collectAsState()
        RelationDesktopScreen(state = relationState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun SimilarAnimeRoute(controller: DesktopAppController, koin: Koin) {
    val animeId = checkNotNull(controller.openSimilarAnimeId)
    key(animeId, koin) {
        val presenter = desktopViewModel { koin.get<SimilarViewModel.Factory>().create(animeId) }
        val similarState by presenter.state.collectAsState()
        SimilarDesktopScreen(state = similarState, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun HomeRecommendationsRoute(koin: Koin, cardSize: Int) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<HomeRecommendationsViewModel>() }
        val recommendationsState by presenter.state.collectAsState()
        HomeRecommendationsDesktopScreen(
            state = recommendationsState,
            onEvent = presenter::setEvent,
            cardSize = cardSize,
        )
    }
}

@Composable
internal fun ViewingOrderAnimeRoute(controller: DesktopAppController, koin: Koin) {
    val animeId = checkNotNull(controller.openViewingOrderAnimeId)
    key(animeId, koin) {
        val presenter = desktopViewModel { koin.get<ViewingOrderViewModel.Factory>().create(animeId) }
        val viewingOrderState by presenter.state.collectAsState()
        ViewingOrderDesktopScreen(state = viewingOrderState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun SubscriptionsAnimeRoute(controller: DesktopAppController, koin: Koin) {
    val animeId = checkNotNull(controller.openSubscriptionsAnimeId)
    key(animeId, koin) {
        val presenter = desktopViewModel { koin.get<SubscriptionsViewModel.Factory>().create(animeId) }
        val subscriptionState by presenter.state.collectAsState()
        SubscriptionsDesktopScreen(state = subscriptionState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun ScreenshotsAnimeRoute(controller: DesktopAppController, koin: Koin) {
    val animeId = checkNotNull(controller.openScreenshotsAnimeId)
    key(animeId, koin) {
        val presenter = desktopViewModel { koin.get<ScreenshotsViewModel.Factory>().create(animeId) }
        val screenshotState by presenter.state.collectAsState()
        ScreenshotsDesktopScreen(state = screenshotState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun DetailsRoute(controller: DesktopAppController, koin: Koin, details: DesktopAnimeDestination, transfers: DesktopDownloadsViewModel, wide: Boolean) {
    key(details.id, koin) {
        val presenter = desktopViewModel {
            koin.get<DetailsViewModel.Factory>().create(details.id, false)
        }
        val state by presenter.state.collectAsState()
        val actions = remember(koin) { koin.get<DesktopEpisodeActions>() }
        val later by remember(details.id) {
            actions.observeLater(details.id)
        }.collectAsState(initial = emptySet())
        val info by produceState<Map<String, AnimeEpisodeInfo>>(emptyMap(), details.id) {
            value = actions.episodeInfo(details.id)
        }
        val preset by remember(details.id) { transfers.source(details.id) }.collectAsState(null)
        val queue by transfers.downloadTasks.collectAsState()
        val showFlags by actions.appearance.showEpisodeFlags.collectAsState(false)
        val flags = if (showFlags) remember(details.id) { actions.flags(details.id) }.collectAsState(emptyMap()).value else emptyMap()
        DetailsDesktopScreen(
            episodeFlags = flags,
            selectedSource = preset,
            onClearSource = { transfers.clearSource(details.id) },
            heights = transfers::heights,
            deleteFile = transfers::delete,
            completedEpisodes = queue.filter { it.animeId == details.id && it.status == DownloadStatus.Done }
                .associate { (it.episode.episodeGroupKey() to it.dubbing) to it.id },
            onOpenDownloads = { controller.selectSection(Section.Downloads) },
            episodeInfo = info,
            watchLater = later,
            onRemoveLater = { actions.removeLater(details.id, it) },
            onToggleWatched = { video, group, progress ->
                actions.toggle(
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
                actions.addLater(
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
                transfers.enqueueEpisode(
                    player = video.player,
                    maxHeight = maxHeight,
                    animeId = details.id,
                    dubbing = video.dubbing,
                    title = state.details?.title ?: details.title,
                    episode = video.episode,
                    url = video.iframeUrl,
                )
                controller.selectSection(Section.Downloads)
            },
        )
    }
}
