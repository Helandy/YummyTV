package su.afk.yummy.tv.feature.main.desktop.navigation

import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopCommentsNavigationTest {
    @Test
    fun navigatorPreservesAllDiscussionParameters() {
        val app = koinApplication { modules(desktopNavigationModule()) }
        try {
            val nav = app.koin.get<ICommentsNavigator>()
            for (type in CommentTargetType.entries) {
                assertEquals(DesktopNavKey.Comments(type, 42, 17, true), nav.getCommentsDest(type, 42, 17, true))
            }
            assertEquals(
                DesktopNavKey.Comments(CommentTargetType.ANIME, 7),
                nav.getAnimeCommentsDest(7),
            )
        } finally { app.close() }
    }

    @Test
    fun closingDiscussionReturnsToDetailsRatherThanPoppingIt() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/comments-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val manager = DesktopNavigationManager()
            manager.attach(controller)
            val details = DesktopAnimeDestination(1, "Anime")
            controller.openDetails(details)
            val post = DesktopNavKey.Comments(CommentTargetType.POST, 1, 12, true)
            manager.navigate(post)
            assertEquals(post, controller.openCommentsDestination)
            manager.back()
            assertNull(controller.openCommentsDestination)
            assertEquals(details, controller.currentDetails)
            manager.back()
            assertNull(controller.currentDetails)
        } finally { prefs.removeNode() }
    }
}
