package su.afk.yummy.tv.data.library.utils

import su.afk.yummy.tv.domain.library.model.LibraryList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LibraryUtilsTest {
    @Test
    fun favoriteAndUnknownIdsNeverReplaceWatchStatus() {
        assertNull(LibraryList.Favorites.id.watchListOrNull())
        assertNull((-1).watchListOrNull())
        assertNull(null.watchListOrNull())
        assertEquals(LibraryList.Watching, 0.watchListOrNull())
        assertEquals(LibraryList.Postponed, 5.watchListOrNull())
    }

    @Test
    fun firstValidOccurrenceWinsWithoutReordering() {
        val rows = listOf(3 to "A", 0 to "B", 3 to "C", -1 to "D", 1 to "E")
        assertEquals(listOf(3 to "A", 1 to "E"), rows.uniqueAnimeBy { it.first })
    }
}
