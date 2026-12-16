package su.afk.yummy.tv.feature.details.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.library.usecase.SetLibraryUserRatingUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.collections.createAndroidCollectionsViewModel
import su.afk.yummy.tv.feature.details.deeplink.AnimeSiteLinkDeepLinkResolver
import su.afk.yummy.tv.feature.details.deeplink.DetailsDeepLinkResolver
import su.afk.yummy.tv.feature.details.deeplink.EpisodesDeepLinkResolver
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayerNavigationHandler
import su.afk.yummy.tv.feature.details.details.handler.playback
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.episodes.createAndroidEpisodesViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.createAndroidEpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchLaterHandler
import su.afk.yummy.tv.feature.details.episodes.handler.createAndroidEpisodeDownloadHandler
import su.afk.yummy.tv.feature.details.episodes.handler.createAndroidEpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.full.FullDetailsViewModel
import su.afk.yummy.tv.feature.details.full.createAndroidFullDetailsViewModel
import su.afk.yummy.tv.feature.details.mapper.toPlayerVideoSource
import su.afk.yummy.tv.feature.details.navigator.DetailsNavigator
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.rating.createAndroidRatingViewModel
import su.afk.yummy.tv.feature.details.rating.handler.RatingMutationHandler
import su.afk.yummy.tv.feature.details.relation.RelationViewModelFactory
import su.afk.yummy.tv.feature.details.relation.createAndroidRelationViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.screenshots.createAndroidScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.similar.createAndroidSimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.sitelink.createAndroidDetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.subscriptions.createAndroidSubscriptionsViewModel
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.trailers.createAndroidTrailersViewModel
import su.afk.yummy.tv.feature.details.utils.resolveDetailsContinueTarget
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.viewingorder.createAndroidViewingOrderViewModel

val featureDetailsPresentationModule = module {
    includes(featureDetailsCommonPresentationModule)
    factory {
        CollectionsViewModel.Factory { animeId ->
            createAndroidCollectionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                collectionNavigator = get(),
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
    factory<DetailsResumeVideoResolver> {
        DetailsResumeVideoResolver { id, videos, progress ->
            val target = resolveDetailsContinueTarget(animeId = id, videos = videos, watchProgress = progress)
            target?.let { videos.firstOrNull { video -> video.toPlayerVideoSource() == it.video } }
        }
    }
    factory {
        EpisodesViewModel.Factory { animeId, pendingEpisode ->
            createAndroidEpisodesViewModel(
                animeId = animeId,
                pendingEpisode = pendingEpisode,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                appLifecycleSettingsStore = get(),
                videoDownloadNavigator = get(),
                getAnimeDetails = get(),
                observeAnimeVideos = get(),
                getAnimeEpisodeInfo = get(),
                observeAnimeEpisodeFlags = get(),
                appearanceSettingsStore = get(),
                refreshAnimeVideos = get(),
                observeAnimeWatchProgress = get(),
                settingsStore = get(),
                observeAccountSession = get(),
                playerNavigationHandler = get(),
                sourceStars = get(),
                downloadHandler = get(),
                watchedHandler = get(),
                watchLaterHandler = get(),
                observeVideoDownloadStatuses = get(),
                observeWatchLaterEpisodes = get(),
                stringProvider = get(),
                analytics = get(),
            )
        }
    }
    factory {
        EpisodeDubbingsViewModel.Factory { animeId, episode ->
            createAndroidEpisodeDubbingsViewModel(
                animeId = animeId,
                episode = episode,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeDetails = get(),
                getAnimeVideos = get(),
                settingsStore = get(),
                playerNavigationHandler = get(),
                sourceStars = get(),
                analytics = get(),
            )
        }
    }
    factory {
        createAndroidEpisodeDownloadHandler(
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
        createAndroidEpisodeWatchedHandler(
            markEpisodeWatchedLocally = get(),
            clearEpisodeWatchProgress = get(),
            saveVideoWatchProgress = get(),
            removeWatchedVideos = get(),
            pendingMutationQueue = get(),
        )
    }
    factory {
        FullDetailsViewModel.Factory { animeId ->
            createAndroidFullDetailsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeDetails = get(),
                stringProvider = get(),
                analytics = get(),
                detailsNavigator = get(),
            )
        }
    }
    factory { DetailsNavigator() }
    factory {
        RatingViewModel.Factory { animeId ->
            createAndroidRatingViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                ratingMutationHandler = get(),
                settingsStore = get(),
                stringProvider = get(),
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
        RelationViewModelFactory { kind, id, url ->
            createAndroidRelationViewModel(
                kind = kind,
                id = id,
                url = url,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                getAnimeRelation = get(),
                stringProvider = get(),
            )
        }
    }
    factory {
        ScreenshotsViewModel.Factory { animeId ->
            createAndroidScreenshotsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeDetails = get(),
                getAnimeEpisodeFrames = get(),
                analytics = get(),
                imageViewNavigator = get(),
            )
        }
    }
    factory {
        SimilarViewModel.Factory { animeId ->
            createAndroidSimilarViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                getAnimeRecommendations = get(),
                setAnimeRecommendationIgnored = get(),
                voteAnimeRecommendation = get(),
                settingsStore = get(),
                stringProvider = get(),
                analytics = get(),
            )
        }
    }
    factory {
        DetailsSiteLinkViewModel.Factory { slug ->
            createAndroidDetailsSiteLinkViewModel(
                slug = slug,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                resolveAnimeId = get(),
            )
        }
    }
    factory {
        SubscriptionsViewModel.Factory { animeId ->
            createAndroidSubscriptionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                subscriptionHandler = get(),
                analytics = get(),
                appLifecycleSettingsStore = get(),
            )
        }
    }
    factory {
        TrailersViewModel.Factory { animeId ->
            createAndroidTrailersViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeTrailers = get(),
                analytics = get(),
            )
        }
    }
    factory {
        ViewingOrderViewModel.Factory { animeId ->
            createAndroidViewingOrderViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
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
