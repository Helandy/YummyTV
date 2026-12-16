package su.afk.yummy.tv.feature.posts.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.details.createAndroidPostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.createAndroidPostsListViewModel
import su.afk.yummy.tv.feature.posts.navigator.PostsNavigator

val featurePostsPresentationModule = module {
    factory { PostDetailsViewModel.Factory { postId -> createAndroidPostDetailsViewModel(
            postId = postId,
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            getPostDetails = get(),
            votePost = get(),
            removePostVote = get(),
            accountNavigator = get(),
            detailsNavigator = get(),
            commentsNavigator = get(),
            imageViewNavigator = get(),
            strings = get(),
            settingsStore = get(),
        ) } }
    factory { createAndroidPostsListViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            navigator = get(),
            getPostCategories = get(),
            getPosts = get(),
        ) }
    factory { PostsNavigator() }
    single<IPostsNavigator> { get<PostsNavigator>() }
}
