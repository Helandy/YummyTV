package su.afk.yummy.tv.feature.posts.ui.mobile.navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Newspaper
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.designsystem.mobile.MobileDetailPlaceholder
import su.afk.yummy.tv.core.designsystem.mobile.layout.detailPaneSceneMetadata
import su.afk.yummy.tv.core.designsystem.mobile.layout.listPaneSceneMetadata
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.scene.listPaneAnchor
import su.afk.yummy.tv.feature.posts.IMobilePostsEntry
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.posts.ui.mobile.details.PostDetailsMobileScreen
import su.afk.yummy.tv.feature.posts.ui.mobile.list.PostsMobileScreen
import su.afk.yummy.tv.feature.posts.navigator.PostDetailsDestination
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_mobile_detail_placeholder
class PostsNavRegistrar() : IMobilePostsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PostsDestination>(metadata = listPaneMetadata()) {
                val vm = appViewModel<PostsListViewModel>()
                ScreenNavigator(vm) { state, effect, events ->
                    PostsMobileScreen(
                        state,
                        effect,
                        events
                    )
                }
            }
            entry<PostDetailsDestination>(metadata = detailPaneSceneMetadata(LIST_DETAIL_SCENE_KEY)) { destination ->
                val vm =
                    appViewModel<PostDetailsViewModel, PostDetailsViewModel.Factory>(key = "post-${destination.postId}") {
                        it.create(destination.postId)
                    }
                ScreenNavigator(vm) { state, effect, events ->
                    PostDetailsMobileScreen(
                        state,
                        effect,
                        events
                    )
                }
            }
        }

    private fun listPaneMetadata() = listPaneAnchor() + listPaneSceneMetadata(
        sceneKey = LIST_DETAIL_SCENE_KEY,
        detailPlaceholder = {
            MobileDetailPlaceholder(
                icon = Icons.Outlined.Newspaper,
                text = stringResource(Res.string.posts_mobile_detail_placeholder),
            )
        },
    )
}

private const val LIST_DETAIL_SCENE_KEY = "posts"
