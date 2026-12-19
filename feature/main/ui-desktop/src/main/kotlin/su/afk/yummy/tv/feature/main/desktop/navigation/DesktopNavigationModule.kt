package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.main.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.glossary.IGlossaryNavigator
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.faq.navigator.FaqDestination
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

fun desktopNavigationModule(): Module = module {
    single { DesktopImageSaver(get()) }
    single { DesktopNavigationManager() }
    single<INavigationManager> { get<DesktopNavigationManager>() }

    single<IDetailsNavigator> {
        object : IDetailsNavigator {
            override fun getDetailsDest(animeId: Int): NavKey = DesktopNavKey.Details(animeId)
            override fun getRandomDetailsDest(animeId: Int): NavKey = DesktopNavKey.Details(animeId)
            override fun getFullDetailsDest(animeId: Int): NavKey = DesktopNavKey.DetailsAuxiliary(animeId, DetailsAuxiliaryKind.FULL)
            override fun getEpisodesDest(animeId: Int, pendingEpisode: String?): NavKey = DesktopNavKey.Episodes(animeId, pendingEpisode)
            override fun getEpisodeDubbingsDest(animeId: Int, episode: String): NavKey = DesktopNavKey.DetailsAuxiliary(animeId, DetailsAuxiliaryKind.EPISODE_DUBBINGS, episode)
            override fun getSubscriptionsDest(animeId: Int): NavKey = DesktopNavKey.Subscriptions(animeId)
            override fun getTrailersDest(animeId: Int): NavKey = DesktopNavKey.DetailsAuxiliary(animeId, DetailsAuxiliaryKind.TRAILERS)
            override fun getSimilarDest(animeId: Int): NavKey = DesktopNavKey.Similar(animeId)
            override fun getViewingOrderDest(animeId: Int): NavKey = DesktopNavKey.ViewingOrder(animeId)
            override fun getScreenshotsDest(animeId: Int): NavKey = DesktopNavKey.Screenshots(animeId)
            override fun getRatingDest(animeId: Int): NavKey = DesktopNavKey.DetailsAuxiliary(animeId, DetailsAuxiliaryKind.RATING)
            override fun getCollectionsDest(animeId: Int): NavKey = DesktopNavKey.DetailsAuxiliary(animeId, DetailsAuxiliaryKind.COLLECTIONS)
            override fun getRelationDest(kind: DetailsRelationKind, id: Int, url: String?): NavKey = DesktopNavKey.Relation(kind, id, url)
        }
    }
    single<ICommentsNavigator> { DesktopCommentsNavigator() }
    single<IReviewsNavigator> {
        object : IReviewsNavigator {
            override fun feed(): NavKey = DesktopNavKey.Reviews(animeId = null)
            override fun list(animeId: Int): NavKey = DesktopNavKey.Reviews(animeId)
            override fun details(reviewId: Int): NavKey = DesktopNavKey.ReviewDetails(reviewId)
        }
    }
    single<IScheduleNavigator> {
        object : IScheduleNavigator {
            override fun getScheduleDest(): NavKey = DesktopNavKey.Schedule
        }
    }
    single<IVideoDownloadNavigator> {
        object : IVideoDownloadNavigator {
            override fun getVideoDownloadDest(): NavKey = DesktopNavKey.Downloads
        }
    }
    single<ISettingsNavigator> {
        object : ISettingsNavigator {
            override fun getSettingsDest(): NavKey = DesktopNavKey.Settings
        }
    }
    single<IPlayerNavigator> {
        object : IPlayerNavigator {
            override fun getPlayerDest(
                iframeUrl: String,
                animeTitle: String,
                episode: String,
                playerName: String,
                dubbing: String,
                selectedVideoId: Int,
                selectedPlayerId: Int?,
                selectedScreenshotUrl: String,
                animeId: Int,
                posterUrl: String,
                resumeFromMs: Long,
            ): NavKey = DesktopNavKey.Player(
                streamUrl = iframeUrl,
                resumeFromMs = resumeFromMs.coerceAtLeast(0),
                animeId = animeId,
                episode = episode,
                videoId = selectedVideoId,
                animeTitle = animeTitle,
                posterUrl = posterUrl,
                playerName = playerName,
                dubbing = dubbing,
                screenshotUrl = selectedScreenshotUrl,
            )

            override fun getDownloadedPlayerDest(downloadId: Long, resumeFromMs: Long): NavKey = DesktopNavKey.NoOp
            override fun getLocalFilePlayerDest(uri: String, title: String): NavKey = DesktopNavKey.Player(uri)
        }
    }
    single<IMessagesNavigator> {
        object : IMessagesNavigator {
            override fun dialogs(): NavKey = DesktopNavKey.Dialogs
            override fun chat(userId: Int, nickname: String, avatarUrl: String?): NavKey = DesktopNavKey.Chat(userId, nickname, avatarUrl)
        }
    }
    single<ICollectionNavigator> {
        object : ICollectionNavigator {
            override fun getCollectionDest(collectionId: Int): NavKey = DesktopNavKey.Collection(collectionId)
            override fun getCollectionsCatalogDest(): NavKey = DesktopNavKey.CollectionsCatalog
        }
    }
    single<IBloggerVideosNavigator> {
        object : IBloggerVideosNavigator {
            override fun feed(): NavKey = DesktopNavKey.BloggerVideos()
            override fun anime(animeId: Int): NavKey = DesktopNavKey.BloggerVideos(animeId)
            override fun blogger(bloggerId: Int): NavKey = DesktopNavKey.BloggerDetails(bloggerId)
            override fun video(videoId: Int): NavKey = DesktopNavKey.BloggerVideoDetails(videoId)
        }
    }
    single<IImageViewNavigator> { DesktopImageNavigator() }
    single<IPostsNavigator> {
        object : IPostsNavigator {
            override fun list(): NavKey = DesktopNavKey.Posts
            override fun details(postId: Int): NavKey = DesktopNavKey.PostDetails(postId)
        }
    }
    single<IGlossaryNavigator> { object : IGlossaryNavigator { override fun getGlossaryDest(): NavKey = GlossaryDestination } }
    single<IFaqNavigator> {
        object : IFaqNavigator {
            override fun getFaqDest(): NavKey = FaqDestination
        }
    }
}
