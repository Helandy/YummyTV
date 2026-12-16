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
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.details.handler.DetailsExtrasHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.handler.DetailsScreenDataHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideoHandler
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.player.IPlayerNavigator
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
    factory { SourceStarsHandler(store = get()) }
    factory {
        val resolver = getOrNull<DetailsResumeVideoResolver>()
        DetailsVideoHandler(
            getAnimeVideos = get(),
            getCachedAnimeVideos = get(),
            refreshAnimeVideos = get(),
            resumeVideo = { id, videos, progress ->
                if (resolver != null) {
                    resolver.resolve(id, videos, progress)
                } else {
                    val last = progress.latestMeaningful(id)
                    last?.let { videos.firstOrNull { video -> video.episode == it.episode } }
                }
            },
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
        val playerNavigator = get<IPlayerNavigator>()
        val playback = getOrNull<DetailsPlayback>() ?: DetailsPlayback(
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
            openDownload = {},
        )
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
                navigateGallery = { url, urls, index ->
                    nav.navigate(imageViewNavigator(imageUrl = url, imageUrls = urls, selectedIndex = index))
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
}
