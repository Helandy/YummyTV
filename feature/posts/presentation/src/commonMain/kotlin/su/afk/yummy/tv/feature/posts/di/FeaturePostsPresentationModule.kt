package su.afk.yummy.tv.feature.posts.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.posts.model.PostDetails
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.posts.navigator.PostsNavigator
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_auth_required
import su.afk.yummy.tv.feature.posts.resources.posts_vote_error
import su.afk.yummy.tv.feature.posts.utils.imageUrls

val featurePostsPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val detailsNavigator = get<IDetailsNavigator>()
        val commentsNavigator = get<ICommentsNavigator>()
        val imageViewNavigator = get<IImageViewNavigator>()
        val settingsStore = get<YaniAccountSettingsStore>()
        PostDetailsViewModel.Factory { postId ->
            PostDetailsViewModel(
                postId = postId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                getPostDetails = get(),
                votePost = get(),
                removePostVote = get(),
                openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                openComments = { count ->
                    nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.POST, postId, count))
                },
                imagesFor = PostDetails::imageUrls,
                showImage = { url, images, index ->
                    nav.navigate(imageViewNavigator(imageUrl = url, imageUrls = images, selectedIndex = index))
                },
                authRequired = { UiText.ComposeRes(Res.string.posts_auth_required) },
                voteError = { UiText.ComposeRes(Res.string.posts_vote_error) },
                userIds = settingsStore.yaniUserId,
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val navigator = get<IPostsNavigator>()
        PostsListViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openPost = { nav.navigateDetail(navigator.details(it)) },
            getPostCategories = get(),
            getPosts = get(),
        )
    }
    factory { PostsNavigator() }
    single<IPostsNavigator> { get<PostsNavigator>() }
}
