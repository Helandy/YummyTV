package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

fun desktopNavigationModule(): Module = module {
    single { DesktopNavigationManager() }
    single<INavigationManager> { get<DesktopNavigationManager>() }

    single<IDetailsNavigator> {
        object : IDetailsNavigator {
            override fun getDetailsDest(animeId: Int): NavKey = DesktopNavKey.Details(animeId)
            override fun getRandomDetailsDest(animeId: Int): NavKey = DesktopNavKey.Details(animeId)
            override fun getFullDetailsDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getEpisodesDest(animeId: Int, pendingEpisode: String?): NavKey = DesktopNavKey.NoOp
            override fun getEpisodeDubbingsDest(animeId: Int, episode: String): NavKey = DesktopNavKey.NoOp
            override fun getSubscriptionsDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getTrailersDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getSimilarDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getViewingOrderDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getScreenshotsDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getRatingDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getCollectionsDest(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun getRelationDest(kind: DetailsRelationKind, id: Int, url: String?): NavKey = DesktopNavKey.NoOp
        }
    }
    single<ICommentsNavigator> {
        object : ICommentsNavigator {
            override fun getCommentsDest(
                targetType: CommentTargetType,
                targetId: Int,
                totalCount: Int?,
                showDetailsAction: Boolean,
            ): NavKey = DesktopNavKey.Comments(targetId)
        }
    }
    single<IReviewsNavigator> {
        object : IReviewsNavigator {
            override fun feed(): NavKey = DesktopNavKey.NoOp
            override fun list(animeId: Int): NavKey = DesktopNavKey.Reviews(animeId)
            override fun details(reviewId: Int): NavKey = DesktopNavKey.NoOp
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
    single<ICollectionNavigator> {
        object : ICollectionNavigator {
            override fun getCollectionDest(collectionId: Int): NavKey = DesktopNavKey.NoOp
            override fun getCollectionsCatalogDest(): NavKey = DesktopNavKey.NoOp
        }
    }
    single<IBloggerVideosNavigator> {
        object : IBloggerVideosNavigator {
            override fun feed(): NavKey = DesktopNavKey.NoOp
            override fun anime(animeId: Int): NavKey = DesktopNavKey.NoOp
            override fun blogger(bloggerId: Int): NavKey = DesktopNavKey.NoOp
            override fun video(videoId: Int): NavKey = DesktopNavKey.NoOp
        }
    }
    single<IImageViewNavigator> {
        object : IImageViewNavigator {
            override fun invoke(
                imageUrl: String,
                imageUrls: List<String>,
                selectedIndex: Int?,
                service: String?,
                creatorName: String?,
                postId: String?,
                postTitle: String?,
                thumbnailUrls: Map<String, String>,
            ): NavKey = DesktopNavKey.NoOp
        }
    }
    single<IPostsNavigator> {
        object : IPostsNavigator {
            override fun list(): NavKey = DesktopNavKey.NoOp
            override fun details(postId: Int): NavKey = DesktopNavKey.NoOp
        }
    }
    single<IFaqNavigator> {
        object : IFaqNavigator {
            override fun getFaqDest(): NavKey = DesktopNavKey.NoOp
        }
    }
    single<ISitePagesNavigator> {
        object : ISitePagesNavigator {
            override fun pages(): NavKey = DesktopNavKey.NoOp
        }
    }
}
