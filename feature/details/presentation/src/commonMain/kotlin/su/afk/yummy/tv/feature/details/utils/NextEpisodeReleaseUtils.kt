package su.afk.yummy.tv.feature.details.utils

import su.afk.yummy.tv.core.model.anime.AnimeEpisodes

/**
 * Номер следующей серии: вышедшие + 1. `null`, если число вышедших неизвестно или все серии уже
 * вышли.
 */
fun AnimeEpisodes.nextEpisodeNumber(): Int? {
    val next = (aired ?: return null) + 1
    val total = count?.takeIf { it > 0 } ?: return next
    return next.takeIf { it <= total }
}

/**
 * Время выхода по часам устройства: для серии в ближайшие 7 дней — «пт, 18:00»,
 * для более далёкой — «22 янв, 03:00».
 */
expect fun Long.formatReleaseWeekdayTime(nowEpochSeconds: Long): String
