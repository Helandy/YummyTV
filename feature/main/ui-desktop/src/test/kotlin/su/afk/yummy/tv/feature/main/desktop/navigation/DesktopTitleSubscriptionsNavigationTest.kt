package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopTitleSubscriptionsNavigationTest {
    @Test fun subscriptionsReturnsToTitleAndAccountList() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/title-subscriptions-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.switchRoot(RootTab.ACCOUNT)
            controller.navigate(MySubscriptionsDestination)
            controller.navigate(DesktopNavKey.Details(42))
            controller.navigate(DesktopNavKey.Subscriptions(42))
            assertEquals(42, controller.openSubscriptionsAnimeId)
            controller.navigateBack()
            assertNull(controller.openSubscriptionsAnimeId)
            assertEquals(42, controller.currentDetails?.id)
            controller.navigateBack()
            assertEquals(MySubscriptionsDestination, controller.backStack.last())
        } finally { prefs.removeNode() }
    }

    @Test fun directAndReplaceRoutesAreHandled() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/title-subscriptions-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.navigate(DesktopNavKey.Details(8))
            controller.replaceDestination(DesktopNavKey.Subscriptions(8))
            assertEquals(8, controller.openSubscriptionsAnimeId)
            controller.navigateBack()
            assertNull(controller.openSubscriptionsAnimeId)
        } finally { prefs.removeNode() }
    }
}
