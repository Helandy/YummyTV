package su.afk.yummy.tv.feature.posts.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.posts.IDesktopPostsEntry
import su.afk.yummy.tv.feature.posts.ui.desktop.details.PostDetailsDesktopScreen
import su.afk.yummy.tv.feature.posts.ui.desktop.list.PostsDesktopScreen
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.posts.navigator.PostDetailsDestination
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination

class PostsDesktopNavRegistrar : IDesktopPostsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PostsDestination> {
                val presenter = appViewModel<PostsListViewModel>()
                val state by presenter.state.collectAsState()
                PostsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<PostDetailsDestination> { dest ->
                val presenter = appViewModel<PostDetailsViewModel, PostDetailsViewModel.Factory>(
                    key = "post-${dest.postId}",
                    creationCallback = { it.create(dest.postId) },
                )
                val state by presenter.state.collectAsState()
                PostDetailsDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
        }
}
