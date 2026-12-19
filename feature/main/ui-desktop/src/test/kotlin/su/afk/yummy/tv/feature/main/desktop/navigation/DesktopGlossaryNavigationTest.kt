package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.Section

class DesktopGlossaryNavigationTest {
    @Test fun glossaryBackReturnsToTheOriginalSection() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/glossary-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            controller.selectSection(Section.Account)
            controller.navigate(GlossaryDestination)
            assertTrue(controller.isGlossaryOpen)
            controller.navigateBack()
            assertFalse(controller.isGlossaryOpen)
            assertTrue(controller.section == Section.Account)
        } finally { prefs.removeNode() }
    }
}
