package su.afk.yummy.tv.feature.bloggers.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosNavigator
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel

val featureBloggersPresentationModule = module {
    factory {
        BloggerDetailsViewModel.Factory { bloggerId ->
            BloggerDetailsViewModel(
                bloggerId = bloggerId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                bloggerVideosNavigator = get(),
                getDetails = get(),
                getVideos = get(),
                setSubscribed = get(),
                stringProvider = get(),
                settingsStore = get(),
            )
        }
    }
    factory {
        BloggerVideosListViewModel.Factory { animeId ->
            BloggerVideosListViewModel(
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                bloggerVideosNavigator = get(),
                getVideos = get(),
                getAnimeVideos = get(),
                getDirectory = get(),
                animeId = animeId,
            )
        }
    }
    factory { BloggerVideosNavigator() }
    factory {
        BloggerVideoDetailsViewModel.Factory { videoId ->
            BloggerVideoDetailsViewModel(
                videoId = videoId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                bloggerVideosNavigator = get(),
                commentsNavigator = get(),
                getDetails = get(),
                setVote = get(),
                stringProvider = get(),
                settingsStore = get(),
            )
        }
    }
    single<IBloggerVideosNavigator> { get<BloggerVideosNavigator>() }
}
