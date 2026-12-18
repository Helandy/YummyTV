package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.faq.navigator.FaqDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopFaqNavigationTest {
    @Test fun faqBackRestoresPreviousAccountAndDoesNotLoseOtherStacks() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/faq-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            controller.openDetails(DesktopAnimeDestination(4, "Title"))
            nav.switchRoot(RootTab.ACCOUNT)
            nav.navigate(FaqDestination)
            assertTrue(controller.isFaqOpen)
            assertEquals(listOf(DesktopNavKey.Root(RootTab.ACCOUNT), FaqDestination), nav.backStack)
            nav.back()
            assertFalse(controller.isFaqOpen)
            assertEquals(listOf(DesktopNavKey.Root(RootTab.ACCOUNT)), nav.backStack)
            nav.restoreRoot(RootTab.HOME)
            assertEquals(4, controller.currentDetails?.id)
        } finally { prefs.removeNode() }
    }

    @Test fun faqSupportsOverlayAndReplacement() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/faq-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            nav.navigate(DesktopNavKey.Details(5))
            nav.navigateApp(FaqDestination)
            assertTrue(controller.isFaqOpen)
            assertEquals(listOf(FaqDestination), nav.appBackStack)
            nav.replace(DesktopNavKey.Details(9))
            assertFalse(controller.isFaqOpen)
            assertEquals(9, controller.currentDetails?.id)
            nav.back()
            assertEquals(5, controller.currentDetails?.id)
            nav.replace(FaqDestination)
            assertTrue(controller.isFaqOpen)
        } finally { prefs.removeNode() }
    }
}
