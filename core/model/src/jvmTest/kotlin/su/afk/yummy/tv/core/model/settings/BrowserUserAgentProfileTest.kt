package su.afk.yummy.tv.core.model.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class BrowserUserAgentProfileTest : BaseUnitTest() {

    @Test
    fun `keeps exactly three main profiles`() {
        assertEquals(
            listOf(
                BrowserUserAgentProfile.WINDOWS_CHROME,
                BrowserUserAgentProfile.LINUX_CHROME,
                BrowserUserAgentProfile.ANDROID_CHROME,
            ),
            BrowserUserAgentProfile.entries,
        )
    }

    @Test
    fun `each profile provides multiple unique chrome versions`() {
        BrowserUserAgentProfile.entries.forEach { profile ->
            assertTrue("${profile.name} should have multiple variants", profile.userAgents.size > 1)
            assertEquals(
                "${profile.name} variants must be unique",
                profile.userAgents.size,
                profile.userAgents.toSet().size,
            )
        }
    }

    @Test
    fun `userAgent selection is deterministic for any seed including negative values`() {
        val seeds = listOf(Int.MIN_VALUE, -42, -1, 0, 1, 7, 13, Int.MAX_VALUE)
        BrowserUserAgentProfile.entries.forEach { profile ->
            seeds.forEach { seed ->
                val first = profile.userAgent(seed)
                val second = profile.userAgent(seed)
                assertEquals(first, second)
                assertTrue(first in profile.userAgents)
            }
            val covered = (0 until profile.userAgents.size).map(profile::userAgent).toSet()
            assertEquals(profile.userAgents.toSet(), covered)
        }
    }

    @Test
    fun `android profile variants always include Mobile token for okcdn`() {
        BrowserUserAgentProfile.ANDROID_CHROME.userAgents.forEach { ua ->
            assertTrue("Missing Mobile token in: $ua", ua.contains("Mobile Safari/"))
        }
    }
}
