package su.afk.yummy.tv.feature.posts.di

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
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
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_auth_required
import su.afk.yummy.tv.feature.posts.resources.posts_vote_error

val desktopPostsPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val posts = get<IPostsNavigator>()
        PostsListViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openPost = { nav.navigateDetail(posts.details(it)) },
            getPostCategories = get(),
            getPosts = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val account = get<IAccountNavigator>()
        val details = get<IDetailsNavigator>()
        val comments = get<ICommentsNavigator>()
        val imageView = get<IImageViewNavigator>()
        val settings = get<YaniAccountSettingsStore>()
        PostDetailsViewModel.Factory { postId ->
            PostDetailsViewModel(
                postId = postId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                getPostDetails = get(),
                votePost = get(),
                removePostVote = get(),
                openAuthor = { nav.navigate(account.getUserProfileDest(it)) },
                openAnime = { nav.navigate(details.getDetailsDest(it)) },
                openComments = { count -> nav.navigate(comments.getCommentsDest(CommentTargetType.POST, postId, count)) },
                imagesFor = { post: PostDetails -> listOfNotNull(post.previewImageUrl) },
                showImage = { url, images, index ->
                    nav.navigate(imageView(imageUrl = url, imageUrls = images, selectedIndex = index))
                },
                authRequired = { runBlocking { getString(Res.string.posts_auth_required) } },
                voteError = { runBlocking { getString(Res.string.posts_vote_error) } },
                userIds = settings.yaniUserId,
            )
        }
    }
}
