package su.afk.yummy.tv.feature.community.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.community.CommunityViewModel

val featureCommunityPresentationModule = module {
    factory {
        CommunityViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            postsNavigator = get(),
            bloggerVideosNavigator = get(),
            messagesNavigator = get(),
            sitePagesNavigator = get(),
            glossaryNavigator = get(),
            accountNavigator = get(),
            reviewsNavigator = get(),
            collectionNavigator = get(),
            scheduleNavigator = get(),
            observeAccountSession = get(),
            getPosts = get(),
            cachedPosts = get(),
            cachedBloggerVideos = get(),
            getBloggerVideos = get(),
        )
    }
}
