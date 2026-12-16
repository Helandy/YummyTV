package su.afk.yummy.tv.core.storage.offlinefirst

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class CacheFreshnessTest : BaseUnitTest() {

    @Test
    fun `entry written right now is fresh`() {
        assertTrue(isCacheFresh(cachedAt = 1_000L, ttlMs = 60_000L, nowMs = 1_000L))
    }

    @Test
    fun `entry strictly within ttl is fresh`() {
        assertTrue(isCacheFresh(cachedAt = 1_000L, ttlMs = 60_000L, nowMs = 60_999L))
    }

    @Test
    fun `entry at exact ttl boundary is stale`() {
        assertFalse(isCacheFresh(cachedAt = 1_000L, ttlMs = 60_000L, nowMs = 61_000L))
    }

    @Test
    fun `entry from the future after clock rollback is stale`() {
        assertFalse(isCacheFresh(cachedAt = 100_000L, ttlMs = 60_000L, nowMs = 1_000L))
    }

    @Test
    fun `non-positive ttl is always stale`() {
        assertFalse(isCacheFresh(cachedAt = 1_000L, ttlMs = 0L, nowMs = 1_000L))
        assertFalse(isCacheFresh(cachedAt = 1_000L, ttlMs = -1_000L, nowMs = 1_000L))
    }
}
