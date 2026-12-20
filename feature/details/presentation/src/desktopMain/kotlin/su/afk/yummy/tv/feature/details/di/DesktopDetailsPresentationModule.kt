package su.afk.yummy.tv.feature.details.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.repository.EpisodeMarkRepository
import su.afk.yummy.tv.domain.library.usecase.SetLibraryUserRatingUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeListHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.rating.handler.RatingMutationHandler
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_rating_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_mutation_error
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

val desktopDetailsPresentationModule = module {
    factory {
        val marks = get<EpisodeMarkRepository>()
        EpisodeListHandler(
            handler = EpisodeWatchedHandler(
                markEpisodeWatchedLocally = { id, episode, video, duration, meta ->
                    marks.mark(id, episode, video, duration, meta.animeTitle, meta.posterUrl)
                },
                clearEpisodeWatchProgress = marks::clear,
                saveVideoWatchProgress = get(),
                removeWatchedVideos = get(),
                pendingMutationQueue = get(),
            ),
            flagsUseCase = get(),
            appearanceStore = get(),
            info = get(),
            observeLaterUseCase = get(),
            addLaterUseCase = get(),
            removeLaterUseCase = get(),
        )
    }
    factory {
        EpisodeDubbingsViewModel.Factory { animeId, episode ->
            val nav = get<INavigationManager>()
            EpisodeDubbingsViewModel(
                animeId = animeId,
                episode = episode,
                errorHandler = get(),
                retryStorage = get(),
                navigateBack = { nav.back() },
                getAnimeDetails = get(),
                getAnimeVideos = get(),
                settingsStore = get<PlayerSettingsStore>(),
                playerNavigationHandler = get(),
                sourceStars = get(),
                analytics = get(),
            )
        }
    }
    factory {
        RatingViewModel.Factory { animeId ->
            val nav = get<INavigationManager>()
            val settings = get<YaniAccountSettingsStore>()
            val handler = RatingMutationHandler(
                getAnimeRatingSummary = get(),
                getAnimeListStats = get(),
                getAnimeUserRating = get(),
                setAnimeRating = get(),
                deleteAnimeRating = get(),
                pendingMutationQueue = get(),
                setLibraryUserRating = get<SetLibraryUserRatingUseCase>()::invoke,
            )
            RatingViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                ratingMutationHandler = handler,
                userIds = settings.yaniUserId,
                loadError = UiText.ComposeRes(Res.string.details_load_error),
                authRequired = { UiText.ComposeRes(Res.string.details_rating_auth_required) },
                analytics = get(),
            )
        }
    }
    factory {
        RelationViewModel.Factory { kind, id, url ->
            val nav = get<INavigationManager>()
            val details = get<IDetailsNavigator>()
            RelationViewModel(
                kind = AnimeRelationKind.valueOf(kind.name), id = id, url = url,
                errorHandler = get(), retryStorage = get(), back = { nav.back() },
                openDetails = { nav.navigate(details.getDetailsDest(it)) },
                openGenre = { nav.navigate(details.getRelationDest(DetailsRelationKind.GENRE, it)) },
                getAnimeRelation = get(),
            )
        }
    }
    factory {
        DetailsSiteLinkViewModel.Factory { slug ->
            val nav = get<INavigationManager>()
            val details = get<IDetailsNavigator>()
            DetailsSiteLinkViewModel(
                slug = slug,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                isCurrent = { nav.backStack.lastOrNull() == DetailsSiteLinkDestination(slug) },
                replaceWithAnime = { nav.replace(details.getDetailsDest(it)) },
                resolveAnimeId = get(),
            )
        }
    }
    factory {
        SimilarViewModel.Factory { animeId ->
            val nav = get<INavigationManager>()
            val details = get<IDetailsNavigator>()
            val settings = get<YaniAccountSettingsStore>()
            SimilarViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openAnime = { nav.navigate(details.getDetailsDest(it)) },
                getAnimeRecommendations = get(),
                setAnimeRecommendationIgnored = get(),
                voteAnimeRecommendation = get(),
                hiddenIdsFlow = settings.hiddenRecommendationIds,
                userIds = settings.yaniUserId,
                authRequired = { UiText.ComposeRes(Res.string.details_similar_auth_required) },
                mutationError = { UiText.ComposeRes(Res.string.details_similar_mutation_error) },
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        ViewingOrderViewModel.Factory { animeId ->
            ViewingOrderViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                getAnimeDetails = get(),
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val appLifecycleSettingsStore = get<AppLifecycleSettingsStore>()
        SubscriptionsViewModel.Factory { animeId ->
            SubscriptionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                subscriptionHandler = get(),
                analytics = get(),
                permissionRequested = appLifecycleSettingsStore.notificationPermissionRequested,
                markRequested = appLifecycleSettingsStore::markNotificationPermissionRequested,
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val imageViewNavigator = get<IImageViewNavigator>()
        ScreenshotsViewModel.Factory { animeId ->
            ScreenshotsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                getAnimeDetails = get(),
                getAnimeEpisodeFrames = get(),
                analytics = get(),
                showImage = { urls, index, fallbacks ->
                    nav.navigate(imageViewNavigator.galleryWithFallbacks(urls, index, fallbacks))
                },
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val downloads = get<IVideoDownloadNavigator>()
        val playerNavigator = get<IPlayerNavigator>()
        DetailsPlayback(
            confirmOpen = { true },
            select = { video, _, _ -> DetailsPlayerSelection.Navigate(video) },
            prepare = { video, title, id, poster, resumeMs ->
                {
                    nav.navigate(
                        playerNavigator.getPlayerDest(
                            iframeUrl = video.iframeUrl,
                            animeTitle = title,
                            episode = video.episode,
                            playerName = video.player,
                            dubbing = video.dubbing,
                            selectedVideoId = video.id,
                            selectedPlayerId = video.playerId,
                            animeId = id,
                            posterUrl = poster,
                            resumeFromMs = resumeMs,
                        ),
                    )
                }
            },
            openDownload = { nav.navigate(downloads.getVideoDownloadDest()) },
        )
    }
}
