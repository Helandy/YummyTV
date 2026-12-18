package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.account.navigator.AccountNotificationsDestination
import su.afk.yummy.tv.feature.account.navigator.UserSearchDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileDestination
import su.afk.yummy.tv.feature.account.navigator.UserProfileByNicknameDestination
import su.afk.yummy.tv.feature.account.navigator.FriendsDestination
import su.afk.yummy.tv.feature.account.navigator.PasswordResetDestination
import su.afk.yummy.tv.feature.account.navigator.ProfileEditDestination
import su.afk.yummy.tv.feature.account.navigator.RegistrationDestination
import su.afk.yummy.tv.feature.account.navigator.LocalAuthDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey.DetailsAuxiliary
import su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopNavigationManagerTest {
    private fun withNavigation(test: (DesktopNavigationManager, DesktopAppController) -> Unit) {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/nav-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val manager = DesktopNavigationManager().also { it.attach(controller) }
            test(manager, controller)
        } finally { prefs.removeNode() }
    }

    @Test fun rootsRetainIndependentStacksAndReselectResetsOnlyCurrent() = withNavigation { nav, controller ->
        controller.openDetails(DesktopAnimeDestination(1, "one"))
        nav.switchRoot(RootTab.CATALOG)
        nav.navigate(DesktopNavKey.Details(2))
        assertEquals(listOf(DesktopNavKey.Root(RootTab.HOME), DesktopNavKey.Details(1)), nav.stack(RootTab.HOME))
        nav.restoreRoot(RootTab.HOME)
        assertEquals(1, controller.currentDetails?.id)
        nav.switchRoot(RootTab.HOME)
        assertNull(controller.currentDetails)
        assertEquals(listOf(DesktopNavKey.Root(RootTab.CATALOG), DesktopNavKey.Details(2)), nav.stack(RootTab.CATALOG))
    }

    @Test fun overlayBackAndPopBackToDoNotPopUnderlyingRoot() = withNavigation { nav, controller ->
        nav.navigate(DesktopNavKey.Details(1))
        val comment = DesktopNavKey.Comments(CommentTargetType.ANIME, 1)
        val review = DesktopNavKey.Reviews(1)
        nav.navigateApp(comment)
        nav.navigate(review)
        assertEquals(listOf(comment, review), nav.appBackStack)
        nav.popBackTo(comment)
        assertEquals(listOf(comment), nav.appBackStack)
        nav.back()
        assertEquals(emptyList(), nav.appBackStack)
        assertEquals(1, controller.currentDetails?.id)
        assertEquals(listOf(DesktopNavKey.Root(RootTab.HOME), DesktopNavKey.Details(1)), nav.backStack)
    }

    @Test fun popBackToAbsentDoesNothingAndInclusiveRootPreservesRoot() = withNavigation { nav, _ ->
        val root = DesktopNavKey.Root(RootTab.HOME)
        nav.navigate(DesktopNavKey.Details(1))
        nav.navigate(DesktopNavKey.Details(2))
        nav.popBackTo(DesktopNavKey.Details(3))
        assertEquals(listOf(root, DesktopNavKey.Details(1), DesktopNavKey.Details(2)), nav.backStack)
        nav.popBackTo(root, inclusive = true)
        assertEquals(listOf(root), nav.backStack)
    }

    @Test fun navigateDetailReplacesTopButNavigatePushes() = withNavigation { nav, _ ->
        nav.navigate(DesktopNavKey.Details(1))
        nav.navigateDetail(DesktopNavKey.Details(2))
        assertEquals(listOf(DesktopNavKey.Root(RootTab.HOME), DesktopNavKey.Details(2)), nav.backStack)
        nav.navigate(DesktopNavKey.Details(3))
        nav.backTwo()
        assertEquals(listOf(DesktopNavKey.Root(RootTab.HOME)), nav.backStack)
    }

    @Test fun resetOtherRootClosesOverlayWithoutSwitchingCurrent() = withNavigation { nav, _ ->
        nav.navigate(DesktopNavKey.Details(1))
        nav.switchRoot(RootTab.CATALOG)
        nav.navigate(DesktopNavKey.Details(2))
        nav.navigateApp(DesktopNavKey.Reviews(2))
        nav.resetRoot(RootTab.HOME)
        assertEquals(RootTab.CATALOG, nav.currentRoot)
        assertEquals(emptyList(), nav.appBackStack)
        assertEquals(listOf(DesktopNavKey.Root(RootTab.HOME)), nav.stack(RootTab.HOME))
        assertEquals(DesktopNavKey.Details(2), nav.backStack.last())
    }

    @Test fun auxiliaryDetailRoutesRetainTheirArgumentsAndPop() = withNavigation { nav, controller ->
        val rating = DetailsAuxiliary(12, DetailsAuxiliaryKind.RATING)
        nav.navigateApp(rating)
        assertEquals(rating, controller.openDetailsAuxiliary)
        controller.navigateBack()
        assertNull(controller.openDetailsAuxiliary)

        val dubbings = DetailsAuxiliary(12, DetailsAuxiliaryKind.EPISODE_DUBBINGS, "4")
        nav.navigate(dubbings)
        assertEquals(dubbings, controller.openDetailsAuxiliary)
    }

    @Test fun generalReviewsFeedIsAClosableAppRoute() = withNavigation { nav, controller ->
        val feed = DesktopNavKey.Reviews(animeId = null)
        nav.navigateApp(feed)
        assertEquals(feed, controller.openReviewsDestination)
        controller.closeDiscussions()
        assertNull(controller.openReviewsDestination)
    }

    @Test fun reviewDetailsRouteCanBeOpenedAndClosed() = withNavigation { nav, controller ->
        nav.navigate(DesktopNavKey.ReviewDetails(77))
        assertEquals(77, controller.openReviewDetailsId)
        controller.navigateBack()
        assertNull(controller.openReviewDetailsId)
    }

    @Test fun postsCommunityAndCollectionsRootsAreAddressable() = withNavigation { nav, controller ->
        nav.switchRoot(RootTab.POSTS)
        assertEquals(RootTab.POSTS, controller.currentRoot)
        assertEquals(true, controller.isPostsOpen)
        nav.switchRoot(RootTab.COMMUNITY)
        assertEquals(true, controller.isCommunityRoot)
        nav.switchRoot(RootTab.COLLECTIONS)
        assertEquals(true, controller.isCollectionsRoot)
    }

    @Test fun postsAndPostDetailsRoutesCanBeOpenedAndClosed() = withNavigation { nav, controller ->
        nav.navigate(DesktopNavKey.Posts)
        assertEquals(true, controller.isPostsOpen)
        nav.navigate(DesktopNavKey.PostDetails(15))
        assertEquals(15, controller.openPostId)
        controller.navigateBack()
        assertEquals(true, controller.isPostsOpen)
    }

    @Test fun messagesRoutesOpenAndReturnToDialogs() = withNavigation { nav, controller ->
        nav.navigate(DesktopNavKey.Dialogs)
        assertEquals(true, controller.isDialogsOpen)
        nav.navigate(DesktopNavKey.Chat(userId = 42, nickname = "friend", avatarUrl = "avatar"))
        assertEquals(42, controller.openChat?.userId)
        assertEquals("friend", controller.openChat?.nickname)
        controller.navigateBack()
        assertEquals(true, controller.isDialogsOpen)
        controller.navigateBack()
        assertEquals(false, controller.isDialogsOpen)
    }

    @Test fun updateRoutePreservesReleaseAndReturns() = withNavigation { nav, controller ->
        val destination = UpdateDestination(version = "1.2.3", apkUrl = "", changelog = "notes", updatesCount = 2, isPrerelease = true)
        nav.navigate(destination)
        assertEquals(destination, controller.openUpdate)
        controller.navigateBack()
        assertEquals(null, controller.openUpdate)
    }

    @Test fun settingsStructureRoutesOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(SettingsHomeBlocksDestination)
        assertEquals(true, controller.isSettingsHomeBlocksOpen)
        controller.navigateBack()
        nav.navigate(SettingsDetailsSectionsDestination)
        assertEquals(true, controller.isSettingsDetailsSectionsOpen)
        controller.navigateBack()
        nav.navigate(SettingsLibraryTabOrderDestination)
        assertEquals(true, controller.isSettingsLibraryTabOrderOpen)
        controller.navigateBack()
    }

    @Test fun registrationRouteCanOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(RegistrationDestination)
        assertEquals(true, controller.isRegistrationOpen)
        controller.navigateBack()
        assertEquals(false, controller.isRegistrationOpen)
    }

    @Test fun profileEditRouteCanOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(ProfileEditDestination)
        assertEquals(true, controller.isProfileEditOpen)
        controller.navigateBack()
        assertEquals(false, controller.isProfileEditOpen)
    }

    @Test fun passwordResetRouteCanOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(PasswordResetDestination)
        assertEquals(true, controller.isPasswordResetOpen)
        controller.navigateBack()
        assertEquals(false, controller.isPasswordResetOpen)
    }

    @Test fun friendsRoutePreservesUserIdAndReturns() = withNavigation { nav, controller ->
        nav.navigate(FriendsDestination(42))
        assertEquals(42, controller.openFriendsUserId)
        controller.navigateBack()
        assertNull(controller.openFriendsUserId)
    }

    @Test fun userProfileRoutesPreserveIdOrNicknameAndReturn() = withNavigation { nav, controller ->
        nav.navigate(UserProfileDestination(42))
        assertEquals(42, controller.openUserProfileId)
        nav.navigate(UserProfileByNicknameDestination("alice"))
        assertEquals("alice", controller.openUserProfileNickname)
        controller.navigateBack()
        assertEquals(42, controller.openUserProfileId)
    }

    @Test fun userSearchRouteCanOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(UserSearchDestination)
        assertEquals(true, controller.isUserSearchOpen)
        controller.navigateBack()
        assertEquals(false, controller.isUserSearchOpen)
    }

    @Test fun localAuthRouteCanOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(LocalAuthDestination)
        assertEquals(true, controller.isLocalAuthOpen)
        controller.navigateBack()
        assertEquals(false, controller.isLocalAuthOpen)
    }

    @Test fun accountNotificationsRouteCanOpenAndReturn() = withNavigation { nav, controller ->
        nav.navigate(AccountNotificationsDestination)
        assertEquals(true, controller.isAccountNotificationsOpen)
        controller.navigateBack()
        assertEquals(false, controller.isAccountNotificationsOpen)
    }

    @Test fun bloggerRoutesPreserveIdsAndNavigateBackThroughTheFlow() = withNavigation { nav, controller ->
        val feed = DesktopNavKey.BloggerVideos()
        nav.navigate(feed)
        assertEquals(feed, controller.openBloggerVideos)
        val anime = DesktopNavKey.BloggerVideos(animeId = 31)
        nav.navigate(anime)
        assertEquals(anime, controller.openBloggerVideos)
        nav.navigate(DesktopNavKey.BloggerDetails(8))
        assertEquals(8, controller.openBloggerId)
        nav.navigate(DesktopNavKey.BloggerVideoDetails(101))
        assertEquals(101, controller.openBloggerVideoId)
        controller.navigateBack()
        assertEquals(8, controller.openBloggerId)
    }

    @Test fun callsBeforeAttachAreReplayedInOrder() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/nav-${UUID.randomUUID()}")
        try {
            val nav = DesktopNavigationManager()
            nav.switchRoot(RootTab.CATALOG)
            nav.navigate(DesktopNavKey.Details(1))
            nav.navigateDetail(DesktopNavKey.Details(2))
            val controller = DesktopAppController({}, prefs)
            nav.attach(controller)
            assertEquals(RootTab.CATALOG, nav.currentRoot)
            assertEquals(listOf(DesktopNavKey.Root(RootTab.CATALOG), DesktopNavKey.Details(2)), nav.backStack)
        } finally { prefs.removeNode() }
    }

}
