package su.afk.yummy.tv.core.utils.formatting

import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class CompactCountTest : BaseUnitTest() {

    @Test
    fun `compact count formats small, thousand and million values`() {
        assertEquals("0", 0.toCompactCount())
        assertEquals("999", 999.toCompactCount())
        assertEquals("1K", 1_000.toCompactCount())
        assertEquals("1.1K", 1_100.toCompactCount())
        assertEquals("2K", 1_970.toCompactCount())
        assertEquals("2M", 2_000_000.toCompactCount())
        assertEquals("2.5M", 2_500_000.toCompactCount())
    }

    @Test
    fun `grouped count inserts comma separators`() {
        assertEquals("0", 0.toGroupedCount())
        assertEquals("999", 999.toGroupedCount())
        assertEquals("1,000", 1_000.toGroupedCount())
        assertEquals("12,345", 12_345.toGroupedCount())
        assertEquals("1,000,000", 1_000_000.toGroupedCount())
        assertEquals("-12,345", (-12_345).toGroupedCount())
    }
}
