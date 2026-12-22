package su.afk.yummy.tv.feature.details.ui.tv.rating.utils

import su.afk.yummy.tv.domain.account.model.AnimeListStats
import su.afk.yummy.tv.domain.account.model.AnimeRatingBucket
import su.afk.yummy.tv.domain.account.model.UserAnimeList

internal fun AnimeListStats.count(list: UserAnimeList): Int = counts[list.id] ?: 0

internal fun List<AnimeRatingBucket>.weightedAverage(): Double? {
    val total = sumOf { it.count }
    if (total <= 0) return null
    val weighted = sumOf { it.rating.toDouble() * it.count.toDouble() }
    return weighted / total.toDouble()
}

