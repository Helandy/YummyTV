package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.pages.navigator.SitePagesDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopSitePagesNavigationTest {
    @Test fun pagesRouteBackReturnsToAccount() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/pages-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            nav.switchRoot(RootTab.ACCOUNT)
            nav.navigate(SitePagesDestination)
            assertTrue(controller.isSitePagesOpen)
            assertEquals(listOf(DesktopNavKey.Root(RootTab.ACCOUNT), SitePagesDestination), nav.backStack)
            nav.back()
            assertFalse(controller.isSitePagesOpen)
            assertEquals(listOf(DesktopNavKey.Root(RootTab.ACCOUNT)), nav.backStack)
        } finally { prefs.removeNode() }
    }
}
