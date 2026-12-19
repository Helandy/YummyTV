package su.afk.yummy.tv.feature.main.desktop.navigation

import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

class DesktopRelationNavigationTest {
    @Test fun titleToStudioToGenreToAnotherTitleAndBack() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/relation-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val studio = DesktopNavKey.Relation(DetailsRelationKind.STUDIO, 2, "studio-slug")
            val genre = DesktopNavKey.Relation(DetailsRelationKind.GENRE, 3)
            controller.navigate(DesktopNavKey.Details(1))
            controller.navigate(studio)
            assertEquals(studio, controller.openRelation)
            controller.navigate(genre)
            assertEquals(genre, controller.openRelation)
            controller.navigate(DesktopNavKey.Details(9))
            assertEquals(9, controller.currentDetails?.id)
            assertNull(controller.openRelation)
            controller.navigateBack(); assertEquals(genre, controller.openRelation)
            controller.navigateBack(); assertEquals(studio, controller.openRelation)
            controller.navigateBack(); assertEquals(1, controller.currentDetails?.id)
        } finally { prefs.removeNode() }
    }
}
