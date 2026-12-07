package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeRecommendation
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationReaction
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.model.anime.AnimeTmdbImages
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.repository.delegate.AnimeDetailsDelegate
import su.afk.yummy.tv.data.details.repository.delegate.AnimeEpisodeMetadataDelegate
import su.afk.yummy.tv.data.details.repository.delegate.AnimeExtrasDelegate
import su.afk.yummy.tv.data.details.repository.delegate.AnimeRecommendationsDelegate
import su.afk.yummy.tv.data.details.repository.delegate.AnimeVideosDelegate
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeWatchProgress
import su.afk.yummy.tv.domain.anime.model.AnimeRelation
import su.afk.yummy.tv.domain.anime.model.AnimeRelationReference
import su.afk.yummy.tv.domain.anime.repository.AnimeRepository
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository

class YaniAnimeRepository(
    api: YaniAnimeApi,
    animeStorage: AnimeStorage,
    accountStorage: AccountStorage,
    settingsStore: YaniAccountSettingsStore,
    private val watchProgressStore: WatchProgressStorage,
    documentCache: DocumentCacheStorage,
    extraVideoRepositories: Set<@JvmSuppressWildcards ExtraVideoRepository> = emptySet(),
    episodeFlagsSources: Set<@JvmSuppressWildcards EpisodeFlagsSource> = emptySet(),
    staticMirrorTmdbSources: Set<@JvmSuppressWildcards StaticMirrorTmdbMetadataSource> = emptySet(),
    staticMirrorCatalogSources: Set<@JvmSuppressWildcards StaticMirrorYaniMirrorSource> = emptySet(),
) : AnimeRepository {

    private val detailsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val detailsDelegate = AnimeDetailsDelegate(
        api = api,
        animeStorage = animeStorage,
        accountStorage = accountStorage,
        settingsStore = settingsStore,
        detailsScope = detailsScope,
    )

    private val videosDelegate = AnimeVideosDelegate(
        api = api,
        animeStorage = animeStorage,
        settingsStore = settingsStore,
        documentCache = documentCache,
        extraVideoRepositories = extraVideoRepositories,
        detailsDelegate = detailsDelegate,
        detailsScope = detailsScope,
    )

    private val recommendationsDelegate = AnimeRecommendationsDelegate(
        api = api,
        animeStorage = animeStorage,
        settingsStore = settingsStore,
        documentCache = documentCache,
    )

    private val episodeMetadataDelegate = AnimeEpisodeMetadataDelegate(
        settingsStore = settingsStore,
        documentCache = documentCache,
        episodeFlagsSources = episodeFlagsSources,
        staticMirrorTmdbSources = staticMirrorTmdbSources,
        staticMirrorCatalogSources = staticMirrorCatalogSources,
        detailsDelegate = detailsDelegate,
    )

    private val extrasDelegate = AnimeExtrasDelegate(
        api = api,
        animeStorage = animeStorage,
        settingsStore = settingsStore,
        documentCache = documentCache,
    )

    override suspend fun getAnimeDetails(animeId: Int, forceRefresh: Boolean): AnimeDetails =
        detailsDelegate.getAnimeDetails(animeId, forceRefresh)

    override suspend fun getCachedAnimeDetails(animeId: Int): AnimeDetails? =
        detailsDelegate.getCachedAnimeDetails(animeId)

    override suspend fun getAnimeVideos(animeId: Int): List<AnimeVideo> =
        videosDelegate.getAnimeVideos(animeId)

    override fun observeAnimeVideos(animeId: Int): Flow<List<AnimeVideo>> =
        videosDelegate.observeAnimeVideos(animeId)

    override suspend fun refreshAnimeVideos(animeId: Int, extraSourceIds: Set<String>?): List<AnimeVideo> =
        videosDelegate.refreshAnimeVideos(animeId, extraSourceIds)

    override suspend fun fetchAnimeVideos(animeId: Int): List<AnimeVideo> =
        videosDelegate.fetchAnimeVideos(animeId)

    override suspend fun getCachedAnimeVideos(animeId: Int): List<AnimeVideo>? =
        videosDelegate.getCachedAnimeVideos(animeId)

    override suspend fun getAnimeRecommendations(animeId: Int, fromAi: Boolean): List<AnimeRecommendation> =
        recommendationsDelegate.getAnimeRecommendations(animeId, fromAi)

    override suspend fun setAnimeRecommendationIgnored(animeId: Int, ignored: Boolean): Boolean =
        recommendationsDelegate.setAnimeRecommendationIgnored(animeId, ignored)

    override suspend fun voteAnimeRecommendation(
        animeId: Int,
        similarAnimeId: Int,
        vote: AnimeRecommendationVote,
    ): AnimeRecommendationReaction =
        recommendationsDelegate.voteAnimeRecommendation(animeId, similarAnimeId, vote)

    override suspend fun getAnimeEpisodeInfo(animeId: Int): Map<String, AnimeEpisodeInfo> =
        episodeMetadataDelegate.getAnimeEpisodeInfo(animeId)

    override suspend fun getAnimeTmdbImages(animeId: Int): AnimeTmdbImages =
        episodeMetadataDelegate.getAnimeTmdbImages(animeId)

    override suspend fun getAnimeEpisodeFrames(animeId: Int, forceRefresh: Boolean): AnimeEpisodeFrames =
        episodeMetadataDelegate.getAnimeEpisodeFrames(animeId, forceRefresh)

    override fun observeAnimeEpisodeFlags(animeId: Int): Flow<Map<String, EpisodeFlags>> =
        episodeMetadataDelegate.observeAnimeEpisodeFlags(animeId)

    override suspend fun getAnimeTrailers(animeId: Int, forceRefresh: Boolean): List<AnimeTrailer> =
        extrasDelegate.getAnimeTrailers(animeId, forceRefresh)

    override suspend fun getAnimeRelation(reference: AnimeRelationReference): AnimeRelation =
        extrasDelegate.getAnimeRelation(reference)

    override fun observeWatchProgress(animeId: Int): Flow<List<AnimeWatchProgress>> =
        watchProgressStore.observeByAnimeId(animeId)
            .map { entries -> entries.map { it.toAnimeWatchProgress() } }
            .distinctUntilChanged()
}
