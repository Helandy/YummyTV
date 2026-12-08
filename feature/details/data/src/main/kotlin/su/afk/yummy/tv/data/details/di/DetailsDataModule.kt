package su.afk.yummy.tv.data.details.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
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
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DetailsDataModule {

    @Binds
    @Singleton
    abstract fun bindEpisodeThumbnailResolver(impl: DefaultEpisodeThumbnailResolver): EpisodeThumbnailResolver

    @Binds
    @Singleton
    abstract fun bindAnimeDetailsRepository(impl: YaniAnimeDetailsRepository): AnimeDetailsRepository

    @Binds
    @Singleton
    abstract fun bindAnimeVideosRepository(impl: YaniAnimeVideosRepository): AnimeVideosRepository

    @Binds
    @Singleton
    abstract fun bindAnimeRecommendationsRepository(
        impl: YaniAnimeRecommendationsRepository,
    ): AnimeRecommendationsRepository

    @Binds
    @Singleton
    abstract fun bindAnimeEpisodeMetadataRepository(
        impl: YaniAnimeEpisodeMetadataRepository,
    ): AnimeEpisodeMetadataRepository

    @Binds
    @Singleton
    abstract fun bindAnimeTrailersRelationsRepository(
        impl: YaniAnimeTrailersRelationsRepository,
    ): AnimeTrailersRelationsRepository

    @Binds
    @Singleton
    abstract fun bindAnimeWatchProgressRepository(
        impl: DefaultAnimeWatchProgressRepository,
    ): AnimeWatchProgressRepository

    companion object {

        @Provides
        @Singleton
        fun provideYaniAnimeApi(
            clientProvider: YaniHttpClientProvider,
            fallback: YaniMirrorFallback,
        ): YaniAnimeApi = YaniAnimeApi(clientProvider, fallback)
    }
}
