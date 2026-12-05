package su.afk.yummy.tv.data.details.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.repository.YaniAnimeRepository
import su.afk.yummy.tv.data.details.thumbnail.DefaultEpisodeThumbnailResolver
import su.afk.yummy.tv.domain.anime.repository.AnimeRepository
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DetailsDataModule {

    @Provides
    @Singleton
    fun provideYaniAnimeApi(clientProvider: YaniHttpClientProvider, fallback: YaniMirrorFallback): YaniAnimeApi =
        YaniAnimeApi(clientProvider, fallback)

    @Provides
    @Singleton
    fun provideEpisodeThumbnailResolver(impl: DefaultEpisodeThumbnailResolver): EpisodeThumbnailResolver = impl

    @Provides
    @Singleton
    fun provideAnimeRepository(
        api: YaniAnimeApi,
        animeStorage: AnimeStorage,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
        watchProgressStore: WatchProgressStorage,
        documentCache: DocumentCacheStorage,
        extraVideoRepositories: Set<@JvmSuppressWildcards ExtraVideoRepository>,
        episodeFlagsSources: Set<@JvmSuppressWildcards EpisodeFlagsSource>,
        staticMirrorTmdbSources: Set<@JvmSuppressWildcards StaticMirrorTmdbMetadataSource>,
        staticMirrorCatalogSources: Set<@JvmSuppressWildcards StaticMirrorYaniMirrorSource>,
    ): AnimeRepository =
        YaniAnimeRepository(
            api,
            animeStorage,
            accountStorage,
            settingsStore,
            watchProgressStore,
            documentCache,
            extraVideoRepositories,
            episodeFlagsSources,
            staticMirrorTmdbSources,
            staticMirrorCatalogSources,
        )
}
