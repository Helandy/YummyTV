package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopHomeRecommendationsNavigationTest {
    @Test fun opensTitleAndReturnsToTheListAndHome() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/home-rec-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.navigate(HomeRecommendationsDestination)
            assertTrue(controller.isHomeRecommendationsOpen)
            controller.navigate(DesktopNavKey.Details(7))
            assertFalse(controller.isHomeRecommendationsOpen)
            assertEquals(7, controller.currentDetails?.id)
            controller.navigateBack()
            assertTrue(controller.isHomeRecommendationsOpen)
            controller.navigateBack()
            assertFalse(controller.isHomeRecommendationsOpen)
        } finally { prefs.removeNode() }
    }
}
