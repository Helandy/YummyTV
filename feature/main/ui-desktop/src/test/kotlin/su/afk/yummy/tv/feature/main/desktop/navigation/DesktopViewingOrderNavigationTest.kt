package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopViewingOrderNavigationTest {
    @Test fun selectingAnotherAnimeAndGoingBackPreservesViewingOrder() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/order-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.navigate(DesktopNavKey.Details(42))
            controller.navigate(DesktopNavKey.ViewingOrder(42))
            assertEquals(42, controller.openViewingOrderAnimeId)
            controller.navigate(DesktopNavKey.Details(99))
            assertNull(controller.openViewingOrderAnimeId)
            assertEquals(99, controller.currentDetails?.id)
            controller.navigateBack()
            assertEquals(42, controller.openViewingOrderAnimeId)
            controller.navigateBack()
            assertEquals(42, controller.currentDetails?.id)
        } finally { prefs.removeNode() }
    }
}
