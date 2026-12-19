package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.feature.collection.CollectionState

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.input.key.key
import org.koin.core.Koin
import su.afk.yummy.tv.feature.bloggers.desktop.BloggerDetailsDesktopScreen
import su.afk.yummy.tv.feature.bloggers.desktop.BloggerVideoDetailsDesktopScreen
import su.afk.yummy.tv.feature.bloggers.desktop.BloggerVideosListDesktopScreen
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.collection.desktop.CollectionDesktopScreen
import su.afk.yummy.tv.feature.collection.desktop.CollectionsCatalogDesktopScreen
import su.afk.yummy.tv.feature.community.CommunityViewModel
import su.afk.yummy.tv.feature.community.desktop.CommunityDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.desktop.ChatDesktopScreen
import su.afk.yummy.tv.feature.messages.desktop.DialogsDesktopScreen
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.posts.desktop.PostDetailsDesktopScreen
import su.afk.yummy.tv.feature.posts.desktop.PostsListDesktopScreen
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.reviews.desktop.ReviewDetailsDesktopScreen
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel

@Composable
internal fun ChatRoute(controller: DesktopAppController, koin: Koin) {
    val route = checkNotNull(controller.openChat)
    key(route, koin) {
        val presenter = desktopViewModel { koin.get<ChatViewModel.Factory>().create(route.userId, route.nickname, route.avatarUrl) }
        val state by presenter.state.collectAsState()
        ChatDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun DialogsRoute(controller: DesktopAppController, koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<DialogsViewModel>() }
        val state by presenter.state.collectAsState()
        DialogsDesktopScreen(
            state = state,
            onEvent = presenter::setEvent,
            onChat = { userId, nickname, avatarUrl ->
                controller.navigate(DesktopNavKey.Chat(userId, nickname, avatarUrl))
            },
        )
    }
}

@Composable
internal fun BloggerVideoRoute(controller: DesktopAppController, koin: Koin) {
    val videoId = checkNotNull(controller.openBloggerVideoId)
    key(videoId, koin) {
        val presenter = desktopViewModel { koin.get<BloggerVideoDetailsViewModel.Factory>().create(videoId) }
        val state by presenter.state.collectAsState()
        BloggerVideoDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun BloggerRoute(controller: DesktopAppController, koin: Koin) {
    val bloggerId = checkNotNull(controller.openBloggerId)
    key(bloggerId, koin) {
        val presenter = desktopViewModel { koin.get<BloggerDetailsViewModel.Factory>().create(bloggerId) }
        val state by presenter.state.collectAsState()
        BloggerDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun BloggerVideosRoute(controller: DesktopAppController, koin: Koin) {
    val route = checkNotNull(controller.openBloggerVideos)
    key(route.animeId, koin) {
        val presenter = desktopViewModel { koin.get<BloggerVideosListViewModel.Factory>().create(route.animeId) }
        val state by presenter.state.collectAsState()
        BloggerVideosListDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun PostRoute(controller: DesktopAppController, koin: Koin) {
    val postId = checkNotNull(controller.openPostId)
    key(postId, koin) {
        val presenter = desktopViewModel { koin.get<PostDetailsViewModel.Factory>().create(postId) }
        val state by presenter.state.collectAsState()
        PostDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun PostsRoute(controller: DesktopAppController, koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<PostsListViewModel>() }
        val state by presenter.state.collectAsState()
        PostsListDesktopScreen(state = state, onEvent = presenter::setEvent, onBack = controller::navigateBack)
    }
}

@Composable
internal fun ReviewDetailsRoute(controller: DesktopAppController, koin: Koin) {
    val reviewId = checkNotNull(controller.openReviewDetailsId)
    key(reviewId, koin) {
        val presenter = desktopViewModel { koin.get<ReviewDetailsViewModel.Factory>().create(reviewId) }
        val state by presenter.state.collectAsState()
        ReviewDetailsDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun CollectionRoute(controller: DesktopAppController, koin: Koin) {
    val collectionId = checkNotNull(controller.openCollectionId)
    key(collectionId, koin) {
        val presenter = desktopViewModel { koin.get<CollectionViewModel.Factory>().create(collectionId) }
        val state by presenter.state.collectAsState()
        val position = controller.collectionPositions[collectionId]
        CollectionDesktopScreen(
            state = state, effect = presenter.effect, initialPosition = position,
            onEvent = { event ->
                if (event is CollectionState.Event.GridScrolled) {
                    controller.collectionPositions[collectionId] = event.index to event.offset
                }
                presenter.setEvent(event)
            },
        )
    }
}

@Composable
internal fun CollectionsRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<CollectionsCatalogViewModel>() }
        val state by presenter.state.collectAsState()
        CollectionsCatalogDesktopScreen(state = state, effect = presenter.effect, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun CommunityRootRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<CommunityViewModel>() }
        val state by presenter.state.collectAsState()
        CommunityDesktopScreen(state, presenter::setEvent)
    }
}
