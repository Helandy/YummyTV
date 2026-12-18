package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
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
