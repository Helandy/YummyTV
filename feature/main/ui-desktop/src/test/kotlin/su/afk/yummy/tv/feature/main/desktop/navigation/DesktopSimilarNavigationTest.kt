package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopSimilarNavigationTest {
    @Test fun openAnotherTitleAndReturnToSimilar() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/similar-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.navigate(DesktopNavKey.Details(42))
            controller.navigate(DesktopNavKey.Similar(42))
            assertEquals(42, controller.openSimilarAnimeId)
            controller.navigate(DesktopNavKey.Details(77))
            assertNull(controller.openSimilarAnimeId)
            assertEquals(77, controller.currentDetails?.id)
            controller.navigateBack()
            assertEquals(42, controller.openSimilarAnimeId)
            controller.navigateBack()
            assertEquals(42, controller.currentDetails?.id)
        } finally { prefs.removeNode() }
    }
}
