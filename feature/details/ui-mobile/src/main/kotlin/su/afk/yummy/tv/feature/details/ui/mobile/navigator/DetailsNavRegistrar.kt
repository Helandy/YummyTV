package su.afk.yummy.tv.feature.details.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.scene.bottomOverlay
import su.afk.yummy.tv.feature.details.IMobileDetailsEntry
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.ui.mobile.collections.CollectionsMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.details.DetailsMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.EpisodesMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.dubbings.EpisodeDubbingsMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.rating.RatingMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.relation.RelationMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.screenshots.ScreenshotsMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.similar.SimilarMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.subscriptions.SubscriptionsMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.trailers.TrailersMobileScreen
import su.afk.yummy.tv.feature.details.ui.mobile.viewingorder.ViewingOrderMobileScreen
import su.afk.yummy.tv.feature.details.navigator.DetailsCollectionsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodeDubbingsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodesDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsRatingDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsScreenshotsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSimilarDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSubscriptionsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailerPlayerDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailersDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsViewingOrderDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModelFactory
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.ui.mobile.trailers.TrailerPlayerMobileScreen
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.ui.mobile.sitelink.DetailsSiteLinkMobileScreen
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel

class DetailsNavRegistrar() : IMobileDetailsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<DetailsSiteLinkDestination> { dest ->
                val viewModel = appViewModel<DetailsSiteLinkViewModel, DetailsSiteLinkViewModel.Factory>(
                    key = "mobile-details-site-link-${dest.slug}",
                    creationCallback = { factory -> factory.create(dest.slug) },
                )
                LaunchedEffect(viewModel) { viewModel.setEvent(su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState.Event.ScreenShown) }
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    DetailsSiteLinkMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsDestination> { dest ->
                val viewModel = appViewModel<DetailsViewModel, DetailsViewModel.Factory>(
                    key = "mobile-details-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId, dest.fromRandom) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    DetailsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsEpisodesDestination> { dest ->
                val viewModel = appViewModel<EpisodesViewModel, EpisodesViewModel.Factory>(
                    key = "mobile-episodes-${dest.animeId}",
                    creationCallback = { factory ->
                        factory.create(
                            dest.animeId,
                            dest.pendingEpisode
                        )
                    },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    EpisodesMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsEpisodeDubbingsDestination>(
                metadata = bottomOverlay(),
            ) { dest ->
                val viewModel =
                    appViewModel<EpisodeDubbingsViewModel, EpisodeDubbingsViewModel.Factory>(
                        key = "mobile-episode-dubbings-${dest.animeId}-${dest.episode}",
                        creationCallback = { factory ->
                            factory.create(
                                dest.animeId,
                                dest.episode
                            )
                        },
                    )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    EpisodeDubbingsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsSubscriptionsDestination>(
                metadata = bottomOverlay(),
            ) { dest ->
                val viewModel =
                    appViewModel<SubscriptionsViewModel, SubscriptionsViewModel.Factory>(
                        key = "mobile-subscriptions-${dest.animeId}",
                        creationCallback = { factory -> factory.create(dest.animeId) },
                    )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SubscriptionsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsTrailersDestination> { dest ->
                val viewModel = appViewModel<TrailersViewModel, TrailersViewModel.Factory>(
                    key = "mobile-trailers-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    TrailersMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsTrailerPlayerDestination> { dest ->
                TrailerPlayerMobileScreen(
                    videoId = dest.videoId,
                    embedUrl = dest.embedUrl,
                    externalUrl = dest.externalUrl,
                    onBack = nav::back,
                )
            }
            entry<DetailsSimilarDestination> { dest ->
                val viewModel = appViewModel<SimilarViewModel, SimilarViewModel.Factory>(
                    key = "mobile-similar-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SimilarMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsViewingOrderDestination> { dest ->
                val viewModel = appViewModel<ViewingOrderViewModel, ViewingOrderViewModel.Factory>(
                    key = "mobile-viewing-order-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ViewingOrderMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsScreenshotsDestination> { dest ->
                val viewModel = appViewModel<ScreenshotsViewModel, ScreenshotsViewModel.Factory>(
                    key = "mobile-screenshots-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ScreenshotsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsRatingDestination> { dest ->
                val viewModel = appViewModel<RatingViewModel, RatingViewModel.Factory>(
                    key = "mobile-rating-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    RatingMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsCollectionsDestination> { dest ->
                val viewModel = appViewModel<CollectionsViewModel, CollectionsViewModel.Factory>(
                    key = "mobile-collections-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    CollectionsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsRelationDestination> { dest ->
                val viewModel = appViewModel<RelationViewModel, RelationViewModelFactory>(
                    key = "mobile-relation-${dest.kind}-${dest.id}-${dest.url}",
                    creationCallback = { factory -> factory.create(dest.kind, dest.id, dest.url) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    RelationMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
