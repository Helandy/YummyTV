package su.afk.yummy.tv.feature.details.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopAnimeSiteLinkTest {
    @Test fun `recognizes supported title pages`() {
        assertEquals("one-piece", desktopAnimeSiteSlug(" https://ru.yummyani.me/catalog/item/one-piece?ref=home "))
        assertEquals("тест", desktopAnimeSiteSlug("HTTP://YANI.TV/catalog/item/%D1%82%D0%B5%D1%81%D1%82"))
        assertEquals("anime_2", desktopAnimeSiteSlug("https://www.yani.tv/catalog/item/anime_2/extra"))
    }

    @Test fun `rejects malformed links, impostor hosts and request delimiters`() {
        listOf(
            "", "https://yani.tv.evil.test/catalog/item/title", "https://yani.tv@evil.test/catalog/item/title",
            "https://evil.test@YANI.TV/catalog/item/title", "file://yani.tv/catalog/item/title",
            "https://yani.tv/catalog/item/", "https://yani.tv/catalog/item/..",
            "https://yani.tv/catalog/item/%2Fadmin", "https://yani.tv/catalog/item/%252fadmin",
            "https://yani.tv/catalog/item/a%3fb", "https://yani.tv/catalog/item/a%23b",
            "https://yani.tv/catalog/item/a%20b", "https://yani.tv/catalog/item/abc%00",
            "https://yani.tv/catalog/item/bad%zz",
        ).forEach { assertNull(desktopAnimeSiteSlug(it), it) }
    }
}
