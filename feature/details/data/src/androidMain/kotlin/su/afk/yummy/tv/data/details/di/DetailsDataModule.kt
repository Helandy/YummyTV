package su.afk.yummy.tv.data.details.di

import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.repository.DefaultAnimeWatchProgressRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeDetailsRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeEpisodeMetadataRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeRecommendationsRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeTrailersRelationsRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeVideosRepository
import su.afk.yummy.tv.data.details.thumbnail.DefaultEpisodeThumbnailResolver
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeTrailersRelationsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository

internal abstract class DetailsDataModule {

    companion object {

        fun provideYaniAnimeApi(
            clientProvider: YaniHttpClientProvider,
            fallback: YaniMirrorFallback,
        ): YaniAnimeApi = YaniAnimeApi(clientProvider::get, fallback)
    }
}
