package su.afk.yummy.tv.data.schedule.mapper

import su.afk.yummy.tv.data.schedule.dto.YaniScheduleEpisodesDto
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleEpisodesMapperTest {
    @Test
    fun unknownCountAndInvalidDatesKeepAnnouncementProgress() {
        val dto = YaniScheduleEpisodesDto(0, 0, Long.MAX_VALUE, -1)
        assertEquals(YaniScheduleEpisodesDto(aired = 0), dto.normalized())
    }

    @Test
    fun acceptsKnownReleaseBoundaries() {
        val dto = YaniScheduleEpisodesDto(12, 3, 253402300799L, 1)
        assertEquals(dto, dto.normalized())
    }
}
