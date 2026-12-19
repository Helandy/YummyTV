package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopImageNavigationTest {
    private val navigator = DesktopImageNavigator()

    @Test fun singleUrlAndGallerySelection() {
        assertEquals(DesktopNavKey.ImageView(listOf("single"), 0), navigator("single"))
        assertEquals(DesktopNavKey.ImageView(listOf("a", "b"), 1), navigator("b", listOf("a", "b")))
        assertEquals(DesktopNavKey.ImageView(listOf("a", "b"), 0), navigator("missing", listOf("a", "b")))
        assertEquals(DesktopNavKey.ImageView(listOf("a", "b"), 1), navigator("a", listOf("a", "b"), 100))
        assertEquals(DesktopNavKey.ImageView(listOf("a", "b"), 0), navigator("b", listOf("a", "b"), -1))
    }

    @Test fun destinationCopiesGalleryAndMetadata() {
        val urls = mutableListOf("a", "b")
        val thumbs = mutableMapOf("a" to "thumb")
        val destination = navigator("b", urls, 1, "site", "creator", "42", "title", thumbs)
        urls.clear(); thumbs.clear()
        assertEquals(DesktopNavKey.ImageView(listOf("a", "b"), 1, "site", "creator", "42", "title", mapOf("a" to "thumb")), destination)
    }

    @Test fun backFromImageRestoresPreviousDiscussionAndDetails() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/image-${UUID.randomUUID()}")
        try {
            val controller = DesktopAppController({}, prefs)
            val nav = DesktopNavigationManager().also { it.attach(controller) }
            val details = DesktopAnimeDestination(7, "Title")
            controller.openDetails(details)
            val comment = DesktopNavKey.Comments(su.afk.yummy.tv.core.model.comments.CommentTargetType.ANIME, 7)
            nav.navigate(comment)
            val image = navigator("url") as DesktopNavKey.ImageView
            nav.navigate(image)
            assertEquals(image, controller.openImageDestination)
            assertNull(controller.openCommentsDestination)
            nav.back()
            assertNull(controller.openImageDestination)
            assertEquals(comment, controller.openCommentsDestination)
            nav.back()
            assertEquals(details, controller.currentDetails)
        } finally { prefs.removeNode() }
    }

    @Test fun fallbackChainsAreCopiedByIndexAndInvalidInputIsRejected() {
        val urls = mutableListOf("a", "a")
        val first = mutableListOf("mirror-one")
        val second = mutableListOf("mirror-two")
        val alternatives = mutableListOf(first, second)
        val result = navigator.galleryWithFallbacks(urls, 1, alternatives)
        first.clear(); second.clear(); urls.clear(); alternatives.clear()
        assertEquals(
            DesktopNavKey.ImageView(listOf("a", "a"), 1, fallbackUrls = listOf(listOf("mirror-one"), listOf("mirror-two"))),
            result,
        )
        kotlin.test.assertFailsWith<IllegalArgumentException> { navigator.galleryWithFallbacks(listOf("a"), 0, emptyList()) }
        kotlin.test.assertFailsWith<IllegalArgumentException> { navigator.galleryWithFallbacks(emptyList(), 0, emptyList()) }
    }


    @Test fun navigatorDefaultRetainsExistingPlatformGalleryBehaviour() {
        var captured: Triple<String, List<String>, Int?>? = null
        val legacy = object : su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator {
            override fun invoke(
                imageUrl: String, imageUrls: List<String>, selectedIndex: Int?, service: String?,
                creatorName: String?, postId: String?, postTitle: String?, thumbnailUrls: Map<String, String>,
            ): androidx.navigation3.runtime.NavKey {
                captured = Triple(imageUrl, imageUrls, selectedIndex)
                return DesktopNavKey.NoOp
            }
        }
        legacy.galleryWithFallbacks(listOf("a", "b"), 9, listOf(emptyList(), listOf("mirror")))
        assertEquals(Triple("b", listOf("a", "b"), 1), captured)
    }

}
