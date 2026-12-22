package su.afk.yummy.tv.data.schedule.utils

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

class ScheduleCacheUtilsTest {
    @Test
    fun expiresExactlyAtOneHourAndRejectsFutureTimestamps() {
        assertFalse(isScheduleFresh((-1).milliseconds))
        assertTrue(isScheduleFresh(0.milliseconds))
        assertTrue(isScheduleFresh(1.hours - 1.milliseconds))
        assertFalse(isScheduleFresh(1.hours))
    }
}
