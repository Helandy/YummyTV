package su.afk.yummy.tv.core.storage.watchprogress

import su.afk.yummy.tv.core.common.episode.episodeNumberOrNull

object ContinueWatchingMerge {

    fun merge(
        feedEntries: List<WatchProgressEntry>,
        localEntries: List<WatchProgressEntry>,
    ): List<WatchProgressEntry> {
        val result = linkedMapOf<Int, WatchProgressEntry>()
        filterDisplayable(feedEntries).forEach { entry ->
            if (entry.animeId <= 0) return@forEach
            val current = result[entry.animeId]
            if (current == null || entry.updatedAt > current.updatedAt) {
                result[entry.animeId] = entry
            }
        }

        bestByAnime(filterDisplayable(localEntries)).forEach { local ->
            val current = result[local.animeId]
            if (current == null || local.updatedAt > current.updatedAt) {
                result[local.animeId] = local
            }
        }

        return result.values.sortedByDescending { it.updatedAt }
    }

    /**
     * Выбирает самую дальнюю local-запись внутри тайтла; свежесть применяется позже
     * при конфликте local-vs-network.
     */
    fun bestByAnime(entries: List<WatchProgressEntry>): List<WatchProgressEntry> {
        val result = linkedMapOf<Int, WatchProgressEntry>()
        entries.forEach { entry ->
            if (entry.animeId <= 0) return@forEach
            val current = result[entry.animeId]
            if (current == null || isFurtherThan(entry, current)) {
                result[entry.animeId] = entry
            }
        }
        return result.values.sortedByDescending { it.updatedAt }
    }

    fun isFurtherThan(
        entry: WatchProgressEntry,
        other: WatchProgressEntry,
    ): Boolean {
        if (entry.animeId <= 0 || entry.animeId != other.animeId) return false
        val episodeNumber = entry.episode.episodeNumberOrNull()
        val otherEpisodeNumber = other.episode.episodeNumberOrNull()
        val episodeComparison = if (episodeNumber != null && otherEpisodeNumber != null) {
            episodeNumber.compareTo(otherEpisodeNumber)
        } else {
            0
        }
        val targetComparison = if (
            WatchProgressStore.isContinueTargetEntry(entry) != WatchProgressStore.isContinueTargetEntry(other)
        ) {
            entry.updatedAt.compareTo(other.updatedAt)
        } else {
            0
        }
        val progressComparison = entry.progressScore().compareTo(other.progressScore())
        val positionComparison = entry.positionMs.compareTo(other.positionMs)
        val comparison = when {
            episodeComparison != 0 -> episodeComparison
            targetComparison != 0 -> targetComparison
            progressComparison != 0 -> progressComparison
            positionComparison != 0 -> positionComparison
            else -> entry.updatedAt.compareTo(other.updatedAt)
        }
        return comparison > 0
    }

    fun filterDisplayable(entries: List<WatchProgressEntry>): List<WatchProgressEntry> {
        val watchedByAnime = entries
            .filter(WatchProgressStore::isWatchedProgressEntry)
            .groupBy { it.animeId }
        return entries.filterNot { entry ->
            WatchProgressStore.isWatchedProgressEntry(entry) ||
                watchedByAnime[entry.animeId].orEmpty().any { watched ->
                    watched.updatedAt >= entry.updatedAt &&
                        !isFurtherThan(entry, watched)
                }
        }
    }

    private fun WatchProgressEntry.progressScore(): Float = WatchProgressStore.progress(positionMs, durationMs)
}
