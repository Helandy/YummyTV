package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeRecommendation
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationReaction
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.network.yani.MirrorDataSkippedException
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.getOrFetchJson
import su.afk.yummy.tv.data.details.dto.YaniRecommendationItemDto
import su.afk.yummy.tv.data.details.dto.YaniRecommendationsDto
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeRecommendationsCache
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeRecommendationsWithReactions
import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import javax.inject.Inject
import javax.inject.Singleton
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeRecommendations as toStoredAnimeRecommendations

private const val ANIME_PUBLIC_EXTRAS_TTL_MS = 6 * 60 * 60 * 1000L
private const val ANIME_PERSONAL_RECOMMENDATIONS_TTL_MS = 5 * 60 * 1000L
private const val ANIME_RECOMMENDATIONS_CACHE_NAMESPACE = "anime-recommendations"

@Singleton
internal class YaniAnimeRecommendationsRepository @Inject constructor(
    private val api: YaniAnimeApi,
    private val animeStorage: AnimeStorage,
    private val settingsStore: YaniAccountSettingsStore,
    private val documentCache: DocumentCacheStorage,
) : AnimeRecommendationsRepository {
    override suspend fun getAnimeRecommendations(
        animeId: Int,
        fromAi: Boolean,
    ): List<AnimeRecommendation> = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        val stored = animeStorage.getRecommendations(animeId, languageCode, fromAi)
        runSuspendCatching {
            val userId = settingsStore.yaniUserId.first().coerceAtLeast(0)
            val response = documentCache.getOrFetchJson<YaniRecommendationsDto>(
                cacheKey = recommendationCacheKey(
                    userId = userId,
                    language = languageCode,
                    animeId = animeId,
                    fromAi = fromAi,
                ),
                ttlMs = if (fromAi) {
                    ANIME_PUBLIC_EXTRAS_TTL_MS
                } else {
                    ANIME_PERSONAL_RECOMMENDATIONS_TTL_MS
                },
                fetch = {
                    api.getAnimeRecommendations(animeId, fromAi).also { dto ->
                        // Пустой ответ не заменяет сохранённые рекомендации (в документ-кэш он тоже не попадает).
                        if (dto.response.isEmpty() && stored?.recommendations?.isNotEmpty() == true) {
                            throw MirrorDataSkippedException()
                        }
                        saveRecommendationsContent(
                            animeId = animeId,
                            languageCode = languageCode,
                            fromAi = fromAi,
                            response = dto.response,
                        )
                    }
                },
            ).response
            response.toAnimeRecommendationsWithReactions(
                animeId = animeId,
                language = languageCode,
                fromAi = fromAi,
                cachedAt = System.currentTimeMillis(),
            )
        }.getOrElse {
            stored?.toStoredAnimeRecommendations()
                ?: emptyList()
        }
    }

    override suspend fun setAnimeRecommendationIgnored(animeId: Int, ignored: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            val response = if (ignored) {
                api.ignoreAnimeRecommendation(animeId)
            } else {
                api.restoreAnimeRecommendation(animeId)
            }
            response.response.also { updated ->
                if (updated) {
                    invalidateRecommendationCache()
                    // Единая точка правды для всех экранов: главная фильтрует ленту по этому набору.
                    settingsStore.setRecommendationHidden(animeId, ignored)
                }
            }
        }

    override suspend fun voteAnimeRecommendation(
        animeId: Int,
        similarAnimeId: Int,
        vote: AnimeRecommendationVote,
    ): AnimeRecommendationReaction = withContext(Dispatchers.IO) {
        val response = if (vote == AnimeRecommendationVote.NONE) {
            api.deleteAnimeRecommendationVote(animeId, similarAnimeId)
        } else {
            api.voteAnimeRecommendation(animeId, similarAnimeId, vote.apiValue)
        }.response
        invalidateRecommendationCache()
        AnimeRecommendationReaction(
            likes = response.likes,
            dislikes = response.dislikes,
            vote = AnimeRecommendationVote.fromApi(response.vote),
        )
    }

    private suspend fun saveRecommendationsContent(
        animeId: Int,
        languageCode: String,
        fromAi: Boolean,
        response: List<YaniRecommendationItemDto>,
    ) {
        val cache = response.toAnimeRecommendationsCache(
            animeId = animeId,
            language = languageCode,
            fromAi = fromAi,
            cachedAt = System.currentTimeMillis(),
        )
        animeStorage.saveRecommendations(cache)
    }

    private suspend fun invalidateRecommendationCache() {
        // Инвалидируем рекомендации только текущего пользователя (по всем anime), а не всех.
        val userId = settingsStore.yaniUserId.first().coerceAtLeast(0)
        documentCache.deleteByPrefix("user:$userId:$ANIME_RECOMMENDATIONS_CACHE_NAMESPACE:")
    }

    private fun recommendationCacheKey(
        userId: Int,
        language: String,
        animeId: Int,
        fromAi: Boolean,
    ): String = "user:$userId:$ANIME_RECOMMENDATIONS_CACHE_NAMESPACE:$language:$animeId:$fromAi"
}
