package su.afk.yummy.tv.feature.posts.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.posts.ITvPostsEntry
import su.afk.yummy.tv.feature.posts.ui.tv.details.PostDetailsTvScreen
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.posts.ui.tv.list.PostsTvScreen
import su.afk.yummy.tv.feature.posts.navigator.PostDetailsDestination
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination

class PostsNavRegistrar() : ITvPostsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PostsDestination> {
                val vm = appViewModel<PostsListViewModel>()
                ScreenNavigator(vm) { state, effect, events ->
                    PostsTvScreen(
                        state,
                        effect,
                        events
                    )
                }
            }
            entry<PostDetailsDestination> { destination ->
                val vm =
                    appViewModel<PostDetailsViewModel, PostDetailsViewModel.Factory>(key = "tv-post-${destination.postId}") {
                        it.create(destination.postId)
                    }
                ScreenNavigator(vm) { state, effect, events ->
                    PostDetailsTvScreen(
                        state,
                        effect,
                        events
                    )
                }
            }
        }
}
