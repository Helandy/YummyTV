package su.afk.yummy.tv.feature.bloggers.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.bloggers.IDesktopBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.ui.desktop.details.BloggerDetailsDesktopScreen
import su.afk.yummy.tv.feature.bloggers.ui.desktop.list.BloggerVideosListDesktopScreen
import su.afk.yummy.tv.feature.bloggers.ui.desktop.video.BloggerVideoDetailsDesktopScreen
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideoDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel

class BloggerVideosDesktopNavRegistrar : IDesktopBloggerVideosEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<BloggerVideosDestination> { dest ->
                val viewModel = appViewModel<BloggerVideosListViewModel, BloggerVideosListViewModel.Factory>(
                    key = "blogger-videos-${dest.animeId ?: "feed"}",
                    creationCallback = { it.create(dest.animeId) },
                )
                val state by viewModel.state.collectAsState()
                BloggerVideosListDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
            entry<BloggerDetailsDestination> { dest ->
                val viewModel = appViewModel<BloggerDetailsViewModel, BloggerDetailsViewModel.Factory>(
                    key = "blogger-${dest.bloggerId}",
                    creationCallback = { it.create(dest.bloggerId) },
                )
                val state by viewModel.state.collectAsState()
                BloggerDetailsDesktopScreen(state = state, effect = viewModel.effect, onEvent = viewModel::setEvent)
            }
            entry<BloggerVideoDetailsDestination> { dest ->
                val viewModel = appViewModel<BloggerVideoDetailsViewModel, BloggerVideoDetailsViewModel.Factory>(
                    key = "blogger-video-${dest.videoId}",
                    creationCallback = { it.create(dest.videoId) },
                )
                val state by viewModel.state.collectAsState()
                BloggerVideoDetailsDesktopScreen(state = state, effect = viewModel.effect, onEvent = viewModel::setEvent)
            }
        }
}
