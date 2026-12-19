package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopSubscriptionsNavigationTest {
    @Test fun accountToSubscriptionsToDetailsAndBack() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/subscriptions-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            nav.switchRoot(RootTab.ACCOUNT)
            nav.navigate(MySubscriptionsDestination)
            assertTrue(controller.isMySubscriptionsOpen)
            nav.navigate(DesktopNavKey.Details(42))
            assertFalse(controller.isMySubscriptionsOpen)
            assertEquals(42, controller.currentDetails?.id)
            nav.back()
            assertTrue(controller.isMySubscriptionsOpen)
            nav.back()
            assertFalse(controller.isMySubscriptionsOpen)
            assertEquals(listOf(DesktopNavKey.Root(RootTab.ACCOUNT)), nav.backStack)
        } finally { prefs.removeNode() }
    }

    @Test fun sharedDestinationCanReplaceAndPop() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/subscriptions-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.switchRoot(RootTab.ACCOUNT)
            controller.navigate(DesktopNavKey.Details(7))
            controller.replaceDestination(MySubscriptionsDestination)
            assertTrue(controller.isMySubscriptionsOpen)
            controller.navigateBack()
            assertEquals(listOf(DesktopNavKey.Root(RootTab.ACCOUNT)), controller.backStack)
        } finally { prefs.removeNode() }
    }
}
