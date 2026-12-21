package su.afk.yummy.tv.feature.bloggers.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.bloggers.ITvBloggerVideosEntry
import su.afk.yummy.tv.feature.bloggers.ui.tv.details.BloggerDetailsTvScreen
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.ui.tv.list.BloggerVideosListTvScreen
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideoDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.bloggers.ui.tv.video.BloggerVideoDetailsTvScreen
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel

class BloggerVideosNavRegistrar() : ITvBloggerVideosEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<BloggerVideosDestination> { destination ->
                val vm =
                    appViewModel<BloggerVideosListViewModel, BloggerVideosListViewModel.Factory>(
                        key = "tv-blogger-videos-${destination.animeId}"
                    ) { it.create(destination.animeId) }
                ScreenNavigator(vm) { state, effect, event ->
                    BloggerVideosListTvScreen(
                        state,
                        effect,
                        event
                    )
                }
            }
            entry<BloggerDetailsDestination> { destination ->
                val vm = appViewModel<BloggerDetailsViewModel, BloggerDetailsViewModel.Factory>(
                    key = "tv-blogger-${destination.bloggerId}"
                ) { it.create(destination.bloggerId) }
                ScreenNavigator(vm) { state, effect, events ->
                    BloggerDetailsTvScreen(
                        state,
                        effect,
                        events
                    )
                }
            }
            entry<BloggerVideoDetailsDestination> { destination ->
                val vm =
                    appViewModel<BloggerVideoDetailsViewModel, BloggerVideoDetailsViewModel.Factory>(
                        key = "tv-blogger-video-${destination.videoId}"
                    ) { it.create(destination.videoId) }
                ScreenNavigator(vm) { state, effect, events ->
                    BloggerVideoDetailsTvScreen(
                        state,
                        effect,
                        events
                    )
                }
            }
        }
}
