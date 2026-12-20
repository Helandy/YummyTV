package su.afk.yummy.tv.feature.details.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.library.usecase.SetLibraryUserRatingUseCase
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.deeplink.AnimeSiteLinkDeepLinkResolver
import su.afk.yummy.tv.feature.details.deeplink.DetailsDeepLinkResolver
import su.afk.yummy.tv.feature.details.deeplink.EpisodesDeepLinkResolver
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayerNavigationHandler
import su.afk.yummy.tv.feature.details.details.handler.playback
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchLaterHandler
import su.afk.yummy.tv.feature.details.episodes.handler.createEpisodeDownloadHandler
import su.afk.yummy.tv.feature.details.episodes.handler.createEpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.full.FullDetailsViewModel
import su.afk.yummy.tv.feature.details.navigator.DetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailerPlayerDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.rating.handler.RatingMutationHandler
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.relation.RelationViewModelFactory
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_enqueue_error
import su.afk.yummy.tv.feature.details.resources.details_download_replace_delete_error
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_added
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_removed
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_rating_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_mutation_error
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

val featureDetailsPresentationModule = module {
    includes(featureDetailsCommonPresentationModule)
    factory {
        val nav = get<INavigationManager>()
        val collectionNavigator = get<ICollectionNavigator>()
        CollectionsViewModel.Factory { animeId ->
            CollectionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
                getAnimeCollections = get(),
                analytics = get(),
            )
        }
    }
    factory { AnimeSiteLinkDeepLinkResolver() }
    factory { DetailsDeepLinkResolver(detailsNavigator = get()) }
    factory { EpisodesDeepLinkResolver(detailsNavigator = get()) }
    factory {
        DetailsPlayerNavigationHandler(
            playerNavigator = get(),
            extraVideoRepositories = getAll<ExtraVideoRepository>().toSet(),
        )
    }
    factory<DetailsPlayback> { get<DetailsPlayerNavigationHandler>().playback(get()) }
    factory {
        val nav = get<INavigationManager>()
        val videoDownloadNavigator = get<IVideoDownloadNavigator>()
        val playerNavigationHandler = get<DetailsPlayerNavigationHandler>()
        val stringProvider = get<StringProvider>()
        EpisodesViewModel.Factory { animeId, pendingEpisode ->
            EpisodesViewModel(
                animeId = animeId,
                pendingEpisode = pendingEpisode,
                errorHandler = get(),
                retryStorage = get(),
                navigateBack = { nav.back() },
                appLifecycleSettingsStore = get(),
                navigateDownloads = { nav.navigate(videoDownloadNavigator.getVideoDownloadDest()) },
                getAnimeDetails = get(),
                observeAnimeVideos = get(),
                getAnimeEpisodeInfo = get(),
                observeAnimeEpisodeFlags = get(),
                appearanceSettingsStore = get(),
                refreshAnimeVideos = get(),
                observeAnimeWatchProgress = get(),
                settingsStore = get<PlayerSettingsStore>(),
                observeAccountSession = get(),
                playerNavigationHandler = playerNavigationHandler.playback(nav),
                sourceStars = get(),
                downloadHandler = get(),
                watchedHandler = get(),
                watchLaterHandler = get(),
                observeVideoDownloadStatuses = get(),
                observeWatchLaterEpisodes = get(),
                watchLaterMessage = { removed ->
                    stringProvider.getString(if (removed) Res.string.details_episode_watch_later_removed else Res.string.details_episode_watch_later_added)
                },
                textEpisodeWatchedSyncFailed = { stringProvider.getString(Res.string.details_episode_watched_sync_failed) },
                textDownloadResolvingQuality = { stringProvider.getString(Res.string.details_download_resolving_quality) },
                textDownloadReplaceDeleteError = { stringProvider.getString(Res.string.details_download_replace_delete_error) },
                textDownloadEnqueueError = { stringProvider.getString(Res.string.details_download_enqueue_error) },
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val playerNavigationHandler = get<DetailsPlayerNavigationHandler>()
        EpisodeDubbingsViewModel.Factory { animeId, episode ->
            EpisodeDubbingsViewModel(
                animeId = animeId,
                episode = episode,
                errorHandler = get(),
                retryStorage = get(),
                navigateBack = { nav.back() },
                getAnimeDetails = get(),
                getAnimeVideos = get(),
                settingsStore = get<PlayerSettingsStore>(),
                playerNavigationHandler = playerNavigationHandler.playback(nav),
                sourceStars = get(),
                analytics = get(),
            )
        }
    }
    factory {
        createEpisodeDownloadHandler(
            resolvePlayerStream = get(),
            prepareDownloadQualities = get(),
            enqueueVideoDownload = get(),
            cancelOrDeleteVideoDownload = get(),
            clearVideoDownloadError = get(),
            downloadSettings = get(),
            thumbnailResolver = get(),
            strings = get(),
        )
    }
    factory { EpisodeWatchLaterHandler(addWatchLaterEpisode = get(), removeWatchLaterEpisode = get()) }
    factory {
        createEpisodeWatchedHandler(
            markEpisodeWatchedLocally = get(),
            clearEpisodeWatchProgress = get(),
            saveVideoWatchProgress = get(),
            removeWatchedVideos = get(),
            pendingMutationQueue = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val stringProvider = get<StringProvider>()
        val detailsNavigator = get<IDetailsNavigator>()
        FullDetailsViewModel.Factory { animeId ->
            FullDetailsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                getAnimeDetails = get(),
                authRequired = { stringProvider.getString(Res.string.details_similar_auth_required) },
                mutationError = { stringProvider.getString(Res.string.details_similar_mutation_error) },
                analytics = get(),
                loadError = UiText.ComposeRes(Res.string.details_load_error),
                openGenre = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, it)) },
                openStudio = { id, url -> nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, id, url)) },
                openDirector = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, it)) },
            )
        }
    }
    factory { DetailsNavigator() }
    factory {
        val nav = get<INavigationManager>()
        val settingsStore = get<YaniAccountSettingsStore>()
        RatingViewModel.Factory { animeId ->
            RatingViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                ratingMutationHandler = get(),
                userIds = settingsStore.yaniUserId,
                loadError = UiText.ComposeRes(Res.string.details_load_error),
                authRequired = { UiText.ComposeRes(Res.string.details_rating_auth_required) },
                analytics = get(),
            )
        }
    }
    factory {
        RatingMutationHandler(
            getAnimeRatingSummary = get(),
            getAnimeListStats = get(),
            getAnimeUserRating = get(),
            setAnimeRating = get(),
            deleteAnimeRating = get(),
            pendingMutationQueue = get(),
            setLibraryUserRating = get<SetLibraryUserRatingUseCase>()::invoke,
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        RelationViewModelFactory { kind, id, url ->
            RelationViewModel(
                kind = AnimeRelationKind.valueOf(kind.name),
                id = id,
                url = url,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                openGenre = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, it)) },
                getAnimeRelation = get(),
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
        val detailsNavigator = get<IDetailsNavigator>()
        val settingsStore = get<YaniAccountSettingsStore>()
        SimilarViewModel.Factory { animeId ->
            SimilarViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                getAnimeRecommendations = get(),
                setAnimeRecommendationIgnored = get(),
                voteAnimeRecommendation = get(),
                hiddenIdsFlow = settingsStore.hiddenRecommendationIds,
                userIds = settingsStore.yaniUserId,
                authRequired = { UiText.ComposeRes(Res.string.details_similar_auth_required) },
                mutationError = { UiText.ComposeRes(Res.string.details_similar_mutation_error) },
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        DetailsSiteLinkViewModel.Factory { slug ->
            DetailsSiteLinkViewModel(
                slug = slug,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                isCurrent = { nav.backStack.lastOrNull() == DetailsSiteLinkDestination(slug) },
                replaceWithAnime = { nav.replace(detailsNavigator.getDetailsDest(it)) },
                resolveAnimeId = get(),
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
        TrailersViewModel.Factory { animeId ->
            TrailersViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openTrailer = {
                    nav.navigate(
                        DetailsTrailerPlayerDestination(
                            videoId = it.youtubeVideoId,
                            embedUrl = it.iframeUrl,
                            externalUrl = it.externalWatchUrl,
                        ),
                    )
                },
                getAnimeTrailers = get(),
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
    single<IDetailsNavigator> { get<DetailsNavigator>() }
    factory<DeepLinkResolver>(named("FeatureDetailsPresentation.bindDetailsDeepLinkResolver")) { get<DetailsDeepLinkResolver>() }
    factory<DeepLinkResolver>(named("FeatureDetailsPresentation.bindEpisodesDeepLinkResolver")) { get<EpisodesDeepLinkResolver>() }
    factory<DeepLinkResolver>(named("FeatureDetailsPresentation.bindAnimeSiteLinkDeepLinkResolver")) { get<AnimeSiteLinkDeepLinkResolver>() }
}
