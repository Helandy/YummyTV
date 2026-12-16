package su.afk.yummy.tv.data.update.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateNetworkUtilsTest {
    @Test
    fun `only confirmed unmetered connections outside roaming allow prefetch`() {
        assertTrue(canPrefetchUpdate(metered = false, unmeteredCapability = true, roaming = false))
        assertFalse(canPrefetchUpdate(metered = false, unmeteredCapability = true, roaming = true))
        assertFalse(canPrefetchUpdate(metered = true, unmeteredCapability = true, roaming = false))
        assertFalse(canPrefetchUpdate(metered = false, unmeteredCapability = false, roaming = false))
        assertFalse(canPrefetchUpdate(metered = true, unmeteredCapability = false, roaming = false))
    }
}
