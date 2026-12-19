package su.afk.yummy.tv.feature.main.desktop.navigation

import org.koin.dsl.koinApplication
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.Section
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopWatchLaterNavigationTest {
    @Test fun episodeNavigationReturnsToWatchLater() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/watchlater-${UUID.randomUUID()}")
        val app = koinApplication { modules(desktopNavigationModule()) }
        try {
            val manager = app.koin.get<DesktopNavigationManager>()
            val controller = DesktopAppController({}, prefs)
            manager.attach(controller)
            manager.navigate(WatchLaterDestination)
            assertEquals(Section.WatchLater, controller.section)
            val dest = app.koin.get<IDetailsNavigator>().getEpisodesDest(8, "01")
            assertEquals(DesktopNavKey.Episodes(8, "01"), dest)
            manager.navigate(dest)
            assertEquals(8, controller.currentDetails?.id)
            assertEquals("01", controller.currentDetails?.pendingEpisode)
            assertEquals(true, controller.currentDetails?.showEpisodes)
            manager.back()
            assertNull(controller.currentDetails)
            assertEquals(Section.WatchLater, controller.section)
        } finally { app.close(); prefs.removeNode() }
    }
}
