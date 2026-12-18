package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopScreenshotsNavigationTest {
    @Test fun imageDialogKeepsGalleryUnderneathAndReturnsToDetails() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/screenshots-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            val details = DesktopAnimeDestination(8, "Title")
            controller.openDetails(details)
            nav.navigate(DesktopNavKey.Screenshots(8))
            assertEquals(8, controller.openScreenshotsAnimeId)
            nav.navigate(DesktopNavKey.ImageView(listOf("a", "b"), 1))
            assertEquals(8, controller.openScreenshotsAnimeId)
            assertEquals(1, controller.openImageDestination?.selectedIndex)
            nav.back()
            assertNull(controller.openImageDestination)
            assertEquals(8, controller.openScreenshotsAnimeId)
            nav.back()
            assertNull(controller.openScreenshotsAnimeId)
            assertEquals(details, controller.currentDetails)
        } finally { prefs.removeNode() }
    }

    @Test fun newerDetailsHideOldGalleryAndBackRestoresIt() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/screenshots-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            nav.navigate(DesktopNavKey.Screenshots(1))
            nav.navigate(DesktopNavKey.Details(2))
            assertNull(controller.openScreenshotsAnimeId)
            nav.back()
            assertEquals(1, controller.openScreenshotsAnimeId)
        } finally { prefs.removeNode() }
    }
}
