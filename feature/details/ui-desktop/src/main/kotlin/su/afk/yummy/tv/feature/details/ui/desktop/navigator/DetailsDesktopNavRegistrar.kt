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
                val presenter = appViewModel<DetailsViewModel, DetailsViewModel.Factory>(
                    key = "details-${dest.animeId}-${dest.fromRandom}",
                    creationCallback = { it.create(dest.animeId, dest.fromRandom) },
                )
                val state by presenter.state.collectAsState()
                DetailsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsEpisodesDestination> { dest ->
                val presenter = appViewModel<EpisodesViewModel, EpisodesViewModel.Factory>(
                    key = "episodes-${dest.animeId}-${dest.pendingEpisode}",
                    creationCallback = { it.create(dest.animeId, dest.pendingEpisode) },
                )
                val state by presenter.state.collectAsState()
                EpisodesDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsFullDestination> { dest ->
                val presenter = appViewModel<FullDetailsViewModel, FullDetailsViewModel.Factory>(
                    key = "full-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                FullDetailsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsTrailersDestination> { dest ->
                val presenter = appViewModel<TrailersViewModel, TrailersViewModel.Factory>(
                    key = "trailers-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                TrailersDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsTrailerPlayerDestination> { dest ->
                val browser = LocalUriHandler.current
                LaunchedEffect(dest) {
                    runCatching { browser.openUri(dest.externalUrl) }
                    nav.back()
                }
            }
            entry<DetailsCollectionsDestination> { dest ->
                val presenter = appViewModel<CollectionsViewModel, CollectionsViewModel.Factory>(
                    key = "collections-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                CollectionsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsEpisodeDubbingsDestination> { dest ->
                val presenter = appViewModel<EpisodeDubbingsViewModel, EpisodeDubbingsViewModel.Factory>(
                    key = "dubbings-${dest.animeId}-${dest.episode}",
                    creationCallback = { it.create(dest.animeId, dest.episode) },
                )
                val state by presenter.state.collectAsState()
                EpisodeDubbingsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsRatingDestination> { dest ->
                val presenter = appViewModel<RatingViewModel, RatingViewModel.Factory>(
                    key = "rating-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                RatingDesktopScreen(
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
                SubscriptionsDesktopScreen(state, presenter.effect, presenter::setEvent)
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
                ViewingOrderDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsScreenshotsDestination> { dest ->
                val presenter = appViewModel<ScreenshotsViewModel, ScreenshotsViewModel.Factory>(
                    key = "screenshots-${dest.animeId}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by presenter.state.collectAsState()
                ScreenshotsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsRelationDestination> { dest ->
                val presenter = appViewModel<RelationViewModel, RelationViewModel.Factory>(
                    key = "relation-${dest.kind}-${dest.id}",
                    creationCallback = { it.create(dest.kind, dest.id, dest.url) },
                )
                val state by presenter.state.collectAsState()
                RelationDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsSiteLinkDestination> { dest ->
                val presenter = appViewModel<DetailsSiteLinkViewModel, DetailsSiteLinkViewModel.Factory>(
                    key = "sitelink-${dest.slug}",
                    creationCallback = { it.create(dest.slug) },
                )
                LaunchedEffect(presenter) { presenter.setEvent(DetailsSiteLinkState.Event.ScreenShown) }
                val state by presenter.state.collectAsState()
                DetailsSiteLinkDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<DetailsSiteLinkInputDestination> {
                val presenter = appViewModel<SiteLinkInputViewModel>()
                val state by presenter.state.collectAsState()
                DetailsSiteLinkInputDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
        }
}
