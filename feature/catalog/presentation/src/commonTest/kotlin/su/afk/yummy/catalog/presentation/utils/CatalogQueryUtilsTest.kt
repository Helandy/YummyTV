package su.afk.yummy.catalog.presentation.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogQueryUtilsTest {
    @Test
    fun minimumLengthAppliesAfterTrimming() {
        assertEquals("", "   ".catalogQuery())
        assertEquals("", " А ".catalogQuery())
        assertEquals("АБ", "  АБ ".catalogQuery())
        assertEquals("А  Б", " А  Б ".catalogQuery())
    }
}
