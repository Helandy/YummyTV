package su.afk.yummy.tv.feature.details.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.details.ITvDetailsEntry
import su.afk.yummy.tv.feature.details.ui.tv.collections.CollectionsTvScreen
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.ui.tv.details.DetailsTvScreen
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.ui.tv.episodes.EpisodesTvScreen
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.ui.tv.episodes.dubbings.EpisodeDubbingsTvScreen
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.ui.tv.full.FullDetailsTvScreen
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
import su.afk.yummy.tv.feature.details.navigator.DetailsSubscriptionsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailerPlayerDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailersDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsViewingOrderDestination
import su.afk.yummy.tv.feature.details.ui.tv.rating.RatingTvScreen
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.ui.tv.relation.RelationTvScreen
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModelFactory
import su.afk.yummy.tv.feature.details.ui.tv.screenshots.ScreenshotsTvScreen
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.ui.tv.similar.SimilarTvScreen
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.ui.tv.subscriptions.SubscriptionsTvScreen
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.ui.tv.trailers.TrailersTvScreen
import su.afk.yummy.tv.feature.details.ui.tv.trailers.TrailerPlayerTvScreen
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.ui.tv.viewingorder.ViewingOrderTvScreen
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.ui.tv.sitelink.DetailsSiteLinkTvScreen
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel

class DetailsNavRegistrar() : ITvDetailsEntry {

    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<DetailsSiteLinkDestination> { dest ->
                val viewModel = appViewModel<DetailsSiteLinkViewModel, DetailsSiteLinkViewModel.Factory>(
                    key = "details-site-link-${dest.slug}",
                    creationCallback = { factory -> factory.create(dest.slug) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    DetailsSiteLinkTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsDestination> { dest ->
                val viewModel = appViewModel<DetailsViewModel, DetailsViewModel.Factory>(
                    key = "details-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId, dest.fromRandom) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    DetailsTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsFullDestination> { dest ->
                val viewModel = appViewModel<FullDetailsViewModel, FullDetailsViewModel.Factory>(
                    key = "full-details-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    FullDetailsTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsEpisodesDestination> { dest ->
                val viewModel = appViewModel<EpisodesViewModel, EpisodesViewModel.Factory>(
                    key = "episodes-${dest.animeId}",
                    creationCallback = { factory ->
                        factory.create(
                            dest.animeId,
                            dest.pendingEpisode
                        )
                    },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    EpisodesTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsEpisodeDubbingsDestination> { dest ->
                val viewModel =
                    appViewModel<EpisodeDubbingsViewModel, EpisodeDubbingsViewModel.Factory>(
                        key = "episode-dubbings-${dest.animeId}-${dest.episode}",
                        creationCallback = { factory ->
                            factory.create(
                                dest.animeId,
                                dest.episode
                            )
                        },
                    )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    EpisodeDubbingsTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsSubscriptionsDestination> { dest ->
                val viewModel =
                    appViewModel<SubscriptionsViewModel, SubscriptionsViewModel.Factory>(
                        key = "subscriptions-${dest.animeId}",
                        creationCallback = { factory -> factory.create(dest.animeId) },
                    )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SubscriptionsTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsTrailersDestination> { dest ->
                val viewModel = appViewModel<TrailersViewModel, TrailersViewModel.Factory>(
                    key = "trailers-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    TrailersTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsTrailerPlayerDestination> { dest ->
                TrailerPlayerTvScreen(
                    videoId = dest.videoId,
                    embedUrl = dest.embedUrl,
                    externalUrl = dest.externalUrl,
                    onBack = nav::back,
                )
            }
            entry<DetailsSimilarDestination> { dest ->
                val viewModel = appViewModel<SimilarViewModel, SimilarViewModel.Factory>(
                    key = "similar-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    SimilarTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsViewingOrderDestination> { dest ->
                val viewModel = appViewModel<ViewingOrderViewModel, ViewingOrderViewModel.Factory>(
                    key = "viewing-order-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ViewingOrderTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsScreenshotsDestination> { dest ->
                val viewModel = appViewModel<ScreenshotsViewModel, ScreenshotsViewModel.Factory>(
                    key = "screenshots-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ScreenshotsTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsRatingDestination> { dest ->
                val viewModel = appViewModel<RatingViewModel, RatingViewModel.Factory>(
                    key = "rating-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    RatingTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }

            entry<DetailsCollectionsDestination> { dest ->
                val viewModel = appViewModel<CollectionsViewModel, CollectionsViewModel.Factory>(
                    key = "collections-${dest.animeId}",
                    creationCallback = { factory -> factory.create(dest.animeId) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    CollectionsTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<DetailsRelationDestination> { dest ->
                val viewModel = appViewModel<RelationViewModel, RelationViewModelFactory>(
                    key = "relation-${dest.kind}-${dest.id}-${dest.url}",
                    creationCallback = { factory -> factory.create(dest.kind, dest.id, dest.url) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    RelationTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
