package su.afk.yummy.tv.data.schedule.storage.mapper

import su.afk.yummy.tv.core.model.anime.defaultUrl
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleCache
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleCacheEntry
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleItemEntry
import su.afk.yummy.tv.core.utils.poster.animePosterOrNull
import su.afk.yummy.tv.data.schedule.dto.YaniScheduleAnimeDto
import su.afk.yummy.tv.data.schedule.mapper.normalized
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleDay
import su.afk.yummy.tv.domain.schedule.model.AnimeScheduleItem

internal fun List<YaniScheduleAnimeDto>.toAnimeScheduleCache(
    language: String,
    cachedAt: Long,
): AnimeScheduleCache =
    AnimeScheduleCache(
        entry = AnimeScheduleCacheEntry(
            language = language,
            cachedAt = cachedAt,
        ),
        items = mapNotNull { item ->
            val animeId = item.animeId ?: return@mapNotNull null
            animeId to item
        }.mapIndexed { index, (animeId, item) ->
            val episodes = item.episodes?.normalized()
            val poster = item.poster?.let { animePosterOrNull(it.small, it.medium, it.big, it.fullsize, it.mega) }
            AnimeScheduleItemEntry(
                language = language,
                position = index,
                animeId = animeId,
                title = item.title,
                posterUrl = poster.defaultUrl(),
                posterSmallUrl = poster?.small,
                posterMediumUrl = poster?.medium,
                posterBigUrl = poster?.big,
                posterFullsizeUrl = poster?.fullsize,
                posterMegaUrl = poster?.mega,
                nextDateEpochSeconds = episodes?.nextDate,
                previousDateEpochSeconds = episodes?.prevDate,
                airedEpisodes = episodes?.aired?.takeIf { it > 0 },
                totalEpisodes = episodes?.count,
            )
        },
    )

internal fun AnimeScheduleCache.toScheduleDays(dayTitle: (Long) -> String): List<AnimeScheduleDay> =
    items
        .sortedBy { it.position }
        .map {
            AnimeScheduleItem(
                animeId = it.animeId,
                title = it.title,
                poster = animePosterOrNull(
                    small = it.posterSmallUrl,
                    medium = it.posterMediumUrl,
                    big = it.posterBigUrl,
                    fullsize = it.posterFullsizeUrl,
                    mega = it.posterMegaUrl,
                ),
                nextDateEpochSeconds = it.nextDateEpochSeconds,
                previousDateEpochSeconds = it.previousDateEpochSeconds,
                airedEpisodes = it.airedEpisodes,
                totalEpisodes = it.totalEpisodes,
            )
        }
        .groupBy { it.nextDateEpochSeconds?.let(dayTitle).orEmpty().ifBlank { "Schedule" } }
        .map { (title, items) ->
            AnimeScheduleDay(
                title = title,
                items = items.sortedBy { it.nextDateEpochSeconds ?: Long.MAX_VALUE },
            )
        }
