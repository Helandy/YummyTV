package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopSiteLinkNavigationTest {
    @Test fun inputResolveReplaceAndBack() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/site-link-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.navigate(DesktopNavKey.SiteLinkInput)
            assertTrue(controller.isSiteLinkInputOpen)
            controller.navigate(DetailsSiteLinkDestination("one-piece"))
            assertFalse(controller.isSiteLinkInputOpen)
            assertEquals("one-piece", controller.openSiteLinkSlug)
            controller.replaceDestination(DesktopNavKey.Details(7))
            assertNull(controller.openSiteLinkSlug)
            assertEquals(7, controller.currentDetails?.id)
            controller.navigateBack()
            assertTrue(controller.isSiteLinkInputOpen)
        } finally { prefs.removeNode() }
    }
}
