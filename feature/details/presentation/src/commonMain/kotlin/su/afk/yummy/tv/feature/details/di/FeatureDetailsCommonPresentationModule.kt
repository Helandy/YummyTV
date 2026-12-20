package su.afk.yummy.tv.feature.details.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.details.handler.DetailsExtrasHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.DetailsScreenDataHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideoHandler
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.full.FullDetailsViewModel
import su.afk.yummy.tv.feature.details.mapper.toPlayerVideoSource
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailerPlayerDestination
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.utils.resolveDetailsContinueTarget
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator

fun interface DetailsResumeVideoResolver {
    fun resolve(
        animeId: Int,
        videos: List<su.afk.yummy.tv.core.model.anime.AnimeVideo>,
        progress: su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex,
    ): su.afk.yummy.tv.core.model.anime.AnimeVideo?
}

val featureDetailsCommonPresentationModule = module {
    factory { DetailsAnalytics(tracker = get()) }
    factory {
        DetailsExtrasHandler(
            getAnimeTrailers = get(),
            getAnimeRatingSummary = get(),
            getAnimeListStats = get(),
            getAnimeCollections = get(),
            getAnimeEpisodeFrames = get(),
        )
    }
    factory {
        DetailsLibraryHandler(
            removeLibraryItem = get(),
            setLibraryFavorite = get(),
            upsertLibraryItem = get(),
            getAnimeListState = get(),
            setAnimeFavorite = get(),
            setAnimeList = get(),
            removeAnimeList = get(),
            pendingMutationQueue = get(),
        )
    }
    factory {
        DetailsScreenDataHandler(
            getAnimeDetails = get(),
            observeAnimeLibraryState = get(),
            observeAnimeWatchProgress = get(),
            observeAnimeUserRating = get(),
            refreshLibraryMetadata = get(),
            observeAccountSession = get(),
            settingsStore = get(),
        )
    }
    single {
        DetailsSubscriptionHandler(
            getAccountSession = get(),
            getAnimeDetails = get(),
            getAnimeVideos = get(),
            refreshAnimeVideos = get(),
            setVideoSubscription = get(),
        )
    }
    factory<DetailsResumeVideoResolver> {
        DetailsResumeVideoResolver { id, videos, progress ->
            val target = resolveDetailsContinueTarget(animeId = id, videos = videos, watchProgress = progress)
            target?.let { videos.firstOrNull { video -> video.toPlayerVideoSource() == it.video } }
        }
    }
    factory { SourceStarsHandler(store = get()) }
    factory {
        val resolver = get<DetailsResumeVideoResolver>()
        DetailsVideoHandler(
            getAnimeVideos = get(),
            getCachedAnimeVideos = get(),
            refreshAnimeVideos = get(),
            resumeVideo = resolver::resolve,
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val commentsNavigator = get<ICommentsNavigator>()
        val reviewsNavigator = get<IReviewsNavigator>()
        val collectionNavigator = get<ICollectionNavigator>()
        val bloggerVideosNavigator = get<IBloggerVideosNavigator>()
        val catalogSearchOpener = get<ICatalogSearchOpener>()
        val imageViewNavigator = get<IImageViewNavigator>()
        val playback = get<DetailsPlayback>()
        DetailsViewModel.Factory { animeId, fromRandom ->
            DetailsViewModel(
                animeId = animeId,
                fromRandom = fromRandom,
                errorHandler = get(),
                retryStorage = get(),
                navigateBack = { nav.back() },
                navigateAccount = { nav.switchRoot(RootTab.ACCOUNT) },
                navigateRandom = { nav.replace(detailsNavigator.getRandomDetailsDest(it)) },
                navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                navigateFullDetails = { nav.navigate(detailsNavigator.getFullDetailsDest(animeId)) },
                navigateEpisodes = { nav.navigate(detailsNavigator.getEpisodesDest(animeId)) },
                navigateEpisodeDubbings = { episode -> nav.navigate(detailsNavigator.getEpisodeDubbingsDest(animeId, episode)) },
                navigateTrailers = { nav.navigate(detailsNavigator.getTrailersDest(animeId)) },
                navigateSimilar = { nav.navigate(detailsNavigator.getSimilarDest(animeId)) },
                navigateViewingOrder = { nav.navigate(detailsNavigator.getViewingOrderDest(animeId)) },
                navigateScreenshots = { nav.navigate(detailsNavigator.getScreenshotsDest(animeId)) },
                navigateRating = { nav.navigate(detailsNavigator.getRatingDest(animeId)) },
                navigateCollections = { nav.navigate(detailsNavigator.getCollectionsDest(animeId)) },
                navigateGenre = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, it)) },
                navigateDirector = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, it)) },
                navigateStudio = { id, url -> nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, id, url)) },
                navigateSubscriptions = { nav.navigate(detailsNavigator.getSubscriptionsDest(animeId)) },
                navigateComments = { nav.navigate(commentsNavigator.getAnimeCommentsDest(animeId, it)) },
                navigateReviews = { nav.navigate(reviewsNavigator.list(animeId)) },
                navigateCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
                navigateBloggers = { nav.navigate(bloggerVideosNavigator.anime(animeId)) },
                navigateSearch = { catalogSearchOpener.openSearch() },
                navigateImage = { nav.navigate(imageViewNavigator(imageUrl = it)) },
                navigateGallery = { urls, index, fallbacks ->
                    nav.navigate(imageViewNavigator.galleryWithFallbacks(urls, index, fallbacks))
                },
                loadError = UiText.ComposeRes(Res.string.details_load_error),
                screenDataHandler = get(),
                libraryHandler = get(),
                videoHandler = get(),
                subscriptionHandler = get(),
                playerNavigationHandler = playback,
                sourceStars = get(),
                extrasHandler = get(),
                getRandomAnime = get(),
                analytics = get(),
                appLifecycleSettingsStore = get(),
                episodePushSettingsStore = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        FullDetailsViewModel.Factory { animeId ->
            FullDetailsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                getAnimeDetails = get(),
                analytics = get(),
                loadError = UiText.ComposeRes(Res.string.details_load_error),
                openGenre = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.GENRE, it)) },
                openStudio = { id, url -> nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.STUDIO, id, url)) },
                openDirector = { nav.navigate(detailsNavigator.getRelationDest(DetailsRelationKind.DIRECTOR, it)) },
            )
        }
    }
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
}
