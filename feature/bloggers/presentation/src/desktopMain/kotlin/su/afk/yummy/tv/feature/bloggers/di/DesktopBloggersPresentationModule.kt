package su.afk.yummy.tv.feature.bloggers.di

import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.bloggers_auth_required
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel
import su.afk.yummy.tv.feature.comments.ICommentsNavigator

val desktopBloggersPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val navigator = get<IBloggerVideosNavigator>()
        val settings = get<YaniAccountSettingsStore>()
        BloggerDetailsViewModel.Factory { bloggerId ->
            BloggerDetailsViewModel(
                bloggerId = bloggerId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openVideo = { nav.navigate(navigator.video(it)) },
                getDetails = get(),
                getVideos = get(),
                setSubscribed = get(),
                authRequired = { getString(Res.string.bloggers_auth_required) },
                userIds = settings.yaniUserId,
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val navigator = get<IBloggerVideosNavigator>()
        BloggerVideosListViewModel.Factory { animeId ->
            BloggerVideosListViewModel(
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                getVideos = get(),
                getAnimeVideos = get(),
                getDirectory = get(),
                openVideo = { nav.navigate(navigator.video(it)) },
                openBlogger = { nav.navigate(navigator.blogger(it)) },
                animeId = animeId,
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val navigator = get<IBloggerVideosNavigator>()
        val comments = get<ICommentsNavigator>()
        val settings = get<YaniAccountSettingsStore>()
        BloggerVideoDetailsViewModel.Factory { videoId ->
            BloggerVideoDetailsViewModel(
                videoId = videoId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openBlogger = { nav.navigate(navigator.blogger(it)) },
                openComments = { count -> nav.navigate(comments.getCommentsDest(CommentTargetType.BLOG_VIDEO, videoId, count)) },
                getDetails = get(),
                setVote = get(),
                authRequired = { getString(Res.string.bloggers_auth_required) },
                userIds = settings.yaniUserId,
            )
        }
    }
}
