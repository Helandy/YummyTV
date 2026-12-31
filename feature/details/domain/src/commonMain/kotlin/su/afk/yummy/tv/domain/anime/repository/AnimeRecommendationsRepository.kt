package su.afk.yummy.tv.domain.anime.repository

import su.afk.yummy.tv.core.model.anime.AnimeRecommendation
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationReaction
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote

interface AnimeRecommendationsRepository {
    suspend fun getAnimeRecommendations(
        animeId: Int,
        fromAi: Boolean,
    ): List<AnimeRecommendation>
    suspend fun setAnimeRecommendationIgnored(
        animeId: Int,
        ignored: Boolean,
    ): Boolean
    suspend fun voteAnimeRecommendation(
        animeId: Int,
        similarAnimeId: Int,
        vote: AnimeRecommendationVote,
    ): AnimeRecommendationReaction
}
