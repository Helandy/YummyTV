package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.ImageViewNavigator

class DesktopImageNavigationTest {
    private val navigator = ImageViewNavigator()

    @Test
    fun singleUrlAndGallerySelection() {
        assertEquals(CommonScreenDestination.ImageViewDest(listOf("single"), 0), navigator("single"))
        assertEquals(CommonScreenDestination.ImageViewDest(listOf("a", "b"), 1), navigator("b", listOf("a", "b")))
        assertEquals(CommonScreenDestination.ImageViewDest(listOf("a", "b"), 0), navigator("missing", listOf("a", "b")))
        assertEquals(CommonScreenDestination.ImageViewDest(listOf("a", "b"), 1), navigator("a", listOf("a", "b"), 100))
        assertEquals(CommonScreenDestination.ImageViewDest(listOf("a", "b"), 0), navigator("b", listOf("a", "b"), -1))
    }

    @Test
    fun destinationCopiesGalleryAndMetadata() {
        val urls = mutableListOf("a", "b")
        val thumbs = mutableMapOf("a" to "thumb")
        val destination = navigator("b", urls, 1, "site", "creator", "42", "title", thumbs)
        urls.clear()
        thumbs.clear()
        assertEquals(
            CommonScreenDestination.ImageViewDest(
                listOf("a", "b"),
                1,
                "site",
                "creator",
                "42",
                "title",
                mapOf("a" to "thumb"),
            ),
            destination,
        )
    }

    @Test
    fun fallbackChainsAreCopiedByIndexAndInvalidInputIsRejected() {
        val urls = mutableListOf("a", "a")
        val first = mutableListOf("mirror-one")
        val second = mutableListOf("mirror-two")
        val alternatives = mutableListOf(first, second)
        val result = navigator.galleryWithFallbacks(urls, 1, alternatives)
        first.clear()
        second.clear()
        urls.clear()
        alternatives.clear()
        assertEquals(
            CommonScreenDestination.ImageViewDest(
                listOf("a", "a"),
                1,
                fallbackUrls = listOf(listOf("mirror-one"), listOf("mirror-two")),
            ),
            result,
        )
        assertFailsWith<IllegalArgumentException> { navigator.galleryWithFallbacks(listOf("a"), 0, emptyList()) }
        assertFailsWith<IllegalArgumentException> { navigator.galleryWithFallbacks(emptyList(), 0, emptyList()) }
    }

    @Test
    fun navigatorDefaultRetainsExistingPlatformGalleryBehaviour() {
        var captured: Triple<String, List<String>, Int?>? = null
        val legacy = object : IImageViewNavigator {
            override fun invoke(
                imageUrl: String,
                imageUrls: List<String>,
                selectedIndex: Int?,
                service: String?,
                creatorName: String?,
                postId: String?,
                postTitle: String?,
                thumbnailUrls: Map<String, String>,
            ): androidx.navigation3.runtime.NavKey {
                captured = Triple(imageUrl, imageUrls, selectedIndex)
                return CommonScreenDestination.ImageViewDest(imageUrls, selectedIndex ?: 0)
            }
        }
        legacy.galleryWithFallbacks(listOf("a", "b"), 9, listOf(emptyList(), listOf("mirror")))
        assertEquals(Triple("b", listOf("a", "b"), 1), captured)
    }
}
