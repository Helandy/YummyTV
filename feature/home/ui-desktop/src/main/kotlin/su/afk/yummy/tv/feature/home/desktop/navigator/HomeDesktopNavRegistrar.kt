package su.afk.yummy.tv.feature.home.desktop.navigator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkInputDestination
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.IDesktopHomeEntry
import su.afk.yummy.tv.feature.home.desktop.HomeDesktopScreen
import su.afk.yummy.tv.feature.home.desktop.HomeRecommendationsDesktopScreen
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsDestination

class HomeDesktopNavRegistrar : IDesktopHomeEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<HomeDestination> {
                val presenter = appViewModel<HomeViewModel>()
                val grid = rememberLazyGridState()
                val cardSize = LocalDesktopCardSize.current
                val state by presenter.state.collectAsState()
                HomeDesktopScreen(
                    onOpenSiteLink = { nav.navigate(DetailsSiteLinkInputDestination) },
                    onOpenReviews = { nav.navigate(ReviewsDestination) },
                    onOpenPosts = { nav.navigate(PostsDestination) },
                    onOpenBloggers = { nav.navigate(BloggerVideosDestination()) },
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                    cardSize = cardSize,
                    grid = grid,
                    onOpenAnime = { animeId, _, _, _, _, _ ->
                        nav.navigate(DetailsDestination(animeId))
                    },
                    onSearchSimilar = { query ->
                        nav.replaceRoot(RootTab.CATALOG, CatalogDestination(initialQuery = query))
                    },
                )
            }
            entry<HomeRecommendationsDestination> {
                val presenter = appViewModel<HomeRecommendationsViewModel>()
                val cardSize = LocalDesktopCardSize.current
                val state by presenter.state.collectAsState()
                HomeRecommendationsDesktopScreen(
                    state = state,
                    onEvent = presenter::setEvent,
                    cardSize = cardSize,
                )
            }
            entry<ContinueWatchingLaunchDestination> { dest ->
                appViewModel<ContinueWatchingLaunchViewModel, ContinueWatchingLaunchViewModelFactory>(
                    key = "desktop-continue-launch-$dest",
                    creationCallback = { it.create(dest) },
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
}
