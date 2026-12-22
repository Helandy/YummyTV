package su.afk.yummy.tv.data.schedule.mapper

import su.afk.yummy.tv.data.schedule.dto.YaniScheduleEpisodesDto

// Дата вне календарного диапазона недоступна для отображения. Ноль вышедших серий допустим у анонсов.
internal fun YaniScheduleEpisodesDto.normalized(): YaniScheduleEpisodesDto = copy(
    count = count?.takeIf { it > 0 },
    aired = aired?.takeIf { it >= 0 },
    nextDate = nextDate?.takeIf { it in 1..253402300799L },
    prevDate = prevDate?.takeIf { it in 1..253402300799L },
)
