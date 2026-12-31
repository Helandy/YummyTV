package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import androidx.navigation3.runtime.NavKey
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.di.core.navigation.coreNavigationModule
import su.afk.yummy.tv.feature.account.navigator.AccountNotificationsDestination
import su.afk.yummy.tv.feature.account.navigator.FriendsDestination
import su.afk.yummy.tv.feature.account.navigator.LocalAuthDestination
import su.afk.yummy.tv.feature.account.navigator.PasswordResetDestination
import su.afk.yummy.tv.feature.account.navigator.ProfileEditDestination
import su.afk.yummy.tv.feature.account.navigator.RegistrationDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileByNicknameDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileDestination
import su.afk.yummy.tv.feature.account.navigator.UserSearchDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideoDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.collection.navigator.CollectionsCatalogDestination
import su.afk.yummy.tv.feature.comments.navigator.CommentsDestination
import su.afk.yummy.tv.feature.community.navigator.CommunityDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsEpisodeDubbingsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsRatingDestination
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.messages.navigator.ChatDestination
import su.afk.yummy.tv.feature.messages.navigator.DialogsDestination
import su.afk.yummy.tv.feature.posts.navigator.PostDetailsDestination
import su.afk.yummy.tv.feature.posts.navigator.PostsDestination
import su.afk.yummy.tv.feature.reviews.navigator.AnimeReviewsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewDetailsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterDestination
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopNavigationManagerTest {
    private fun withNavigation(test: (INavigationManager) -> Unit) {
        val app = koinApplication {
            modules(
                coreNavigationModule,
                module {
                    factory<Map<RootTab, NavKey>> { DesktopRootTabs.provideRootTabs() }
                },
            )
        }
        try {
            test(app.koin.get())
        } finally {
            app.close()
        }
    }

    @Test
    fun rootsRetainIndependentStacksIncludingDesktopSections() = withNavigation { nav ->
        nav.navigate(DetailsDestination(1))
        nav.switchRoot(RootTab.CATALOG)
        nav.navigate(DetailsDestination(2))
        assertEquals(listOf<NavKey>(HomeDestination, DetailsDestination(1)), nav.stack(RootTab.HOME))
        nav.restoreRoot(RootTab.HOME)
        assertEquals(DetailsDestination(1), nav.backStack.last())
        nav.switchRoot(RootTab.HOME)
        assertEquals(listOf<NavKey>(HomeDestination), nav.stack(RootTab.HOME))
        assertEquals(listOf<NavKey>(CatalogDestination(), DetailsDestination(2)), nav.stack(RootTab.CATALOG))

        nav.switchRoot(RootTab.WATCH_LATER)
        assertEquals(WatchLaterDestination, nav.backStack.last())
        nav.switchRoot(RootTab.DOWNLOADS)
        assertEquals(VideoDownloadDestination, nav.backStack.last())
    }

    @Test
    fun overlayBackAndPopBackToDoNotPopUnderlyingRoot() = withNavigation { nav ->
        nav.navigate(DetailsDestination(1))
        val comment = CommentsDestination(CommentTargetType.ANIME.name, 1)
        val review = AnimeReviewsDestination(1)
        nav.navigateApp(comment)
        nav.navigate(review)
        assertEquals(listOf<NavKey>(comment, review), nav.appBackStack)
        nav.popBackTo(comment)
        assertEquals(listOf<NavKey>(comment), nav.appBackStack)
        nav.back()
        assertEquals(emptyList(), nav.appBackStack)
        assertEquals(listOf<NavKey>(HomeDestination, DetailsDestination(1)), nav.backStack)
    }

    @Test
    fun navigateDetailReplacesTopButNavigatePushes() = withNavigation { nav ->
        nav.navigate(DetailsDestination(1))
        nav.navigateDetail(DetailsDestination(2))
        assertEquals(listOf<NavKey>(HomeDestination, DetailsDestination(2)), nav.backStack)
        nav.navigate(DetailsDestination(3))
        nav.backTwo()
        assertEquals(listOf<NavKey>(HomeDestination), nav.backStack)
    }

    @Test
    fun featureApiDestinationsPushAndPopCleanlyAcrossAllDesktopFeatures() = withNavigation { nav ->
        val flow = listOf<NavKey>(
            DetailsRatingDestination(12),
            DetailsEpisodeDubbingsDestination(12, "4"),
            ReviewsDestination,
            ReviewDetailsDestination(77),
            PostsDestination,
            PostDetailsDestination(15),
            DialogsDestination,
            ChatDestination(42, "friend", "avatar"),
            UpdateDestination(
                version = "1.2.3",
                apkUrl = "",
                changelog = "notes",
                updatesCount = 2,
                isPrerelease = true,
            ),
            SettingsHomeBlocksDestination,
            SettingsDetailsSectionsDestination,
            SettingsLibraryTabOrderDestination,
            RegistrationDestination,
            ProfileEditDestination,
            PasswordResetDestination,
            FriendsDestination(42),
            UserProfileDestination(42),
            UserProfileByNicknameDestination("alice"),
            UserSearchDestination,
            LocalAuthDestination,
            AccountNotificationsDestination,
            BloggerVideosDestination(),
            BloggerVideosDestination(31),
            BloggerDetailsDestination(8),
            BloggerVideoDetailsDestination(101),
        )
        flow.forEach { dest ->
            nav.navigate(dest)
            assertEquals(dest, nav.backStack.last())
            nav.back()
            assertEquals(HomeDestination, nav.backStack.last())
        }

        nav.switchRoot(RootTab.COMMUNITY)
        assertEquals(CommunityDestination, nav.backStack.last())
        nav.switchRoot(RootTab.COLLECTIONS)
        assertEquals(CollectionsCatalogDestination, nav.backStack.last())
    }
}
