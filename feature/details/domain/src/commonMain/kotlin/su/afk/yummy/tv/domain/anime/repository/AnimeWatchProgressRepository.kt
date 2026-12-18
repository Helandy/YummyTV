package su.afk.yummy.tv.domain.anime.repository

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress

interface AnimeWatchProgressRepository {
    suspend fun allMeaningfulVideoProgress(): List<AnimeWatchProgress>
    fun observeWatchProgress(animeId: Int): Flow<List<AnimeWatchProgress>>
}
