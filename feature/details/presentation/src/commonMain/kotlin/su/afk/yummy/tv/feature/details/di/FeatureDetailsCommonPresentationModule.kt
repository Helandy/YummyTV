package su.afk.yummy.tv.feature.details.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.collections.CollectionsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.details.handler.DetailsExtrasHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsLibraryHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsScreenDataHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.DetailsVideoHandler
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.full.FullDetailsViewModel
import su.afk.yummy.tv.feature.details.mapper.toPlayerVideoSource
import su.afk.yummy.tv.feature.details.trailers.TrailersViewModel
import su.afk.yummy.tv.feature.details.utils.resolveDetailsContinueTarget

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
        DetailsViewModel.Factory { animeId, fromRandom ->
            DetailsViewModel(
                animeId = animeId,
                fromRandom = fromRandom,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                commentsNavigator = get(),
                reviewsNavigator = get(),
                collectionNavigator = get(),
                bloggerVideosNavigator = get(),
                catalogSearchOpener = get(),
                imageViewNavigator = get(),
                screenDataHandler = get(),
                libraryHandler = get(),
                videoHandler = get(),
                subscriptionHandler = get(),
                playerNavigationHandler = get(),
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
        FullDetailsViewModel.Factory { animeId ->
            FullDetailsViewModel(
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
    factory {
        CollectionsViewModel.Factory { animeId ->
            CollectionsViewModel(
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
    factory {
        TrailersViewModel.Factory { animeId ->
            TrailersViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeTrailers = get(),
                analytics = get(),
            )
        }
    }
}
