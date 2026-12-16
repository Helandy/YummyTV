package su.afk.yummy.schedule.presentation.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleUtilsTest {
    @Test
    fun keepsStableOrderForSimultaneousAndUnknownReleases() {
        val rows = listOf(null, 5L, 3L, null, 3L).withIndex().toList()
        assertEquals(listOf(2, 4, 1, 0, 3), rows.orderedReleases { it.value }.map { it.index })
    }
}
