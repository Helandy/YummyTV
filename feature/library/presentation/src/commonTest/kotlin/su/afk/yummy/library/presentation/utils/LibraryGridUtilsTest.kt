package su.afk.yummy.library.presentation.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryGridUtilsTest {
    @Test
    fun deduplicatesBeforeSortingAndKeepsServerOrderByDefault() {
        val rows = listOf(2 to "Z", 1 to "B", 2 to "A")
        assertEquals(rows.take(2), rows.libraryGridRows(id = { it.first }))
        assertEquals(
            listOf(1 to "B", 2 to "Z"),
            rows.libraryGridRows(id = { it.first }, comparator = compareBy { it.second }),
        )
    }
}
