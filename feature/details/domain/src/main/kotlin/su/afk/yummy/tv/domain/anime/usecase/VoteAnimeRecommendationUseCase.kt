package su.afk.yummy.tv.domain.anime.usecase

import su.afk.yummy.tv.core.model.anime.AnimeRecommendationReaction
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import javax.inject.Inject

/** Сохраняет оценку сходства между выбранным аниме и рекомендацией. */
class VoteAnimeRecommendationUseCase @Inject constructor(
    private val repository: AnimeRecommendationsRepository,
) {
    suspend operator fun invoke(
        animeId: Int,
        similarAnimeId: Int,
        vote: AnimeRecommendationVote,
    ): AnimeRecommendationReaction =
        repository.voteAnimeRecommendation(animeId, similarAnimeId, vote)
}
