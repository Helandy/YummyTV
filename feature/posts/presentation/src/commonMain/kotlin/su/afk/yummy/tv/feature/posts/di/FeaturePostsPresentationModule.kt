package su.afk.yummy.tv.feature.posts.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.posts.navigator.PostsNavigator

val featurePostsPresentationModule = module {
    factory {
        PostDetailsViewModel.Factory { postId ->
            PostDetailsViewModel(
                postId = postId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                detailsNavigator = get(),
                commentsNavigator = get(),
                imageViewNavigator = get(),
                getPostDetails = get(),
                votePost = get(),
                removePostVote = get(),
                settingsStore = get(),
            )
        }
    }
    factory {
        PostsListViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            postsNavigator = get(),
            getPostCategories = get(),
            getPosts = get(),
        )
    }
    factory { PostsNavigator() }
    single<IPostsNavigator> { get<PostsNavigator>() }
}
