package su.afk.yummy.tv.feature.details.ui.desktop.navigator

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.details.IDesktopDetailsEntry
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.ui.desktop.collections.CollectionsDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.details.DetailsDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.EpisodesDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.dubbings.EpisodeDubbingsDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.full.FullDetailsDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.rating.RatingDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.relation.RelationDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.screenshots.ScreenshotsDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.similar.SimilarDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.sitelink.DetailsSiteLinkDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.sitelink.DetailsSiteLinkInputDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.subscriptions.SubscriptionsDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.trailers.TrailersDesktopScreen
import su.afk.yummy.tv.feature.details.ui.desktop.viewingorder.ViewingOrderDesktopScreen
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.full.FullDetailsViewModel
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
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailerPlayerDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailersDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsViewingOrderDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.sitelink.SiteLinkInputViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel

class DetailsDesktopNavRegistrar : IDesktopDetailsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<DetailsDestination> { dest ->
                val viewModel = appViewModel<DetailsViewModel, DetailsViewModel.Factory>(
                    key = "details-${dest.animeId}-${dest.fromRandom}",
                    creationCallback = { it.create(dest.animeId, dest.fromRandom) },
                )
                val state by viewModel.state.collectAsState()
                DetailsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsEpisodesDestination> { dest ->
                val viewModel = appViewModel<EpisodesViewModel, EpisodesViewModel.Factory>(
                    key = "episodes-${dest.animeId}-${dest.pendingEpisode}",
                    creationCallback = { it.create(dest.animeId, dest.pendingEpisode) },
                )
                val state by viewModel.state.collectAsState()
                EpisodesDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsFullDestination> { dest ->
                val viewModel = appViewModel<FullDetailsViewModel, FullDetailsViewModel.Factory>(
                    key = "full-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                FullDetailsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsTrailersDestination> { dest ->
                val viewModel = appViewModel<TrailersViewModel, TrailersViewModel.Factory>(
                    key = "trailers-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                TrailersDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsTrailerPlayerDestination> { dest ->
                val browser = LocalUriHandler.current
                LaunchedEffect(dest) {
                    runCatching { browser.openUri(dest.externalUrl) }
                    nav.back()
                }
            }
            entry<DetailsCollectionsDestination> { dest ->
                val viewModel = appViewModel<CollectionsViewModel, CollectionsViewModel.Factory>(
                    key = "collections-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                CollectionsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsEpisodeDubbingsDestination> { dest ->
                val viewModel = appViewModel<EpisodeDubbingsViewModel, EpisodeDubbingsViewModel.Factory>(
                    key = "dubbings-${dest.animeId}-${dest.episode}",
                    creationCallback = { it.create(dest.animeId, dest.episode) },
                )
                val state by viewModel.state.collectAsState()
                EpisodeDubbingsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsRatingDestination> { dest ->
                val viewModel = appViewModel<RatingViewModel, RatingViewModel.Factory>(
                    key = "rating-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                RatingDesktopScreen(
                    state = state,
                    effect = viewModel.effect,
                    onEvent = viewModel::setEvent,
                )
            }
            entry<DetailsSubscriptionsDestination> { dest ->
                val viewModel = appViewModel<SubscriptionsViewModel, SubscriptionsViewModel.Factory>(
                    key = "subscriptions-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                SubscriptionsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsSimilarDestination> { dest ->
                val viewModel = appViewModel<SimilarViewModel, SimilarViewModel.Factory>(
                    key = "similar-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                SimilarDesktopScreen(state = state, effect = viewModel.effect, onEvent = viewModel::setEvent)
            }
            entry<DetailsViewingOrderDestination> { dest ->
                val viewModel = appViewModel<ViewingOrderViewModel, ViewingOrderViewModel.Factory>(
                    key = "viewing-order-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                ViewingOrderDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsScreenshotsDestination> { dest ->
                val viewModel = appViewModel<ScreenshotsViewModel, ScreenshotsViewModel.Factory>(
                    key = "screenshots-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                ScreenshotsDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsRelationDestination> { dest ->
                val viewModel = appViewModel<RelationViewModel, RelationViewModel.Factory>(
                    key = "relation-${dest.kind}-${dest.id}",
                    creationCallback = { it.create(dest.kind, dest.id, dest.url) },
                )
                val state by viewModel.state.collectAsState()
                RelationDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsSiteLinkDestination> { dest ->
                val viewModel = appViewModel<DetailsSiteLinkViewModel, DetailsSiteLinkViewModel.Factory>(
                    key = "sitelink-${dest.slug}",
                    creationCallback = { it.create(dest.slug) },
                )
                LaunchedEffect(viewModel) { viewModel.setEvent(DetailsSiteLinkState.Event.ScreenShown) }
                val state by viewModel.state.collectAsState()
                DetailsSiteLinkDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<DetailsSiteLinkInputDestination> {
                val viewModel = appViewModel<SiteLinkInputViewModel>()
                val state by viewModel.state.collectAsState()
                DetailsSiteLinkInputDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
        }
}
