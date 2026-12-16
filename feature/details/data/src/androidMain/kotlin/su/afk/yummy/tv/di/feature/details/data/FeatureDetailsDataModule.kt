package su.afk.yummy.tv.di.feature.details.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.data.details.di.DetailsDataModule
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.repository.DefaultAnimeWatchProgressRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeDetailsRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeEpisodeMetadataRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeRecommendationsRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeTrailersRelationsRepository
import su.afk.yummy.tv.data.details.repository.YaniAnimeVideosRepository
import su.afk.yummy.tv.data.details.thumbnail.DefaultEpisodeThumbnailResolver
import su.afk.yummy.tv.data.details.thumbnail.TmdbEpisodePreviews
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeTrailersRelationsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository

val featureDetailsDataModule = module {
    single { DefaultAnimeWatchProgressRepository(watchProgressStore = get()) }
    single { YaniAnimeDetailsRepository(
            api = get(),
            animeStorage = get(),
            accountStorage = get(),
            settingsStore = get(),
            detailsScope = get(named("IoApplicationScope")),
        ) }
    single { YaniAnimeEpisodeMetadataRepository(
            settingsStore = get(),
            documentCache = get(),
            episodeFlagsSources = getAll<EpisodeFlagsSource>().toSet(),
            staticMirrorTmdbSources = getAll<StaticMirrorTmdbMetadataSource>().toSet(),
            staticMirrorCatalogSources = getAll<StaticMirrorYaniMirrorSource>().toSet(),
            detailsRepository = get(),
        ) }
    single { YaniAnimeRecommendationsRepository(
            api = get(),
            animeStorage = get(),
            settingsStore = get(),
            documentCache = get(),
        ) }
    single { YaniAnimeTrailersRelationsRepository(
            api = get(),
            animeStorage = get(),
            settingsStore = get(),
            documentCache = get(),
        ) }
    single { YaniAnimeVideosRepository(
            api = get(),
            animeStorage = get(),
            settingsStore = get(),
            documentCache = get(),
            extraVideoRepositories = getAll<ExtraVideoRepository>().toSet(),
            detailsRepository = get(),
            detailsScope = get(named("IoApplicationScope")),
        ) }
    single { DefaultEpisodeThumbnailResolver(
            tmdbPreviews = get(),
            getCachedAnimeVideos = get(),
            resolveKodikThumbnailUrl = get(),
        ) }
    single { TmdbEpisodePreviews(
            getAnimeTmdbImages = get(),
            interfaceModePreferences = get(),
            scope = get(named("IoApplicationScope")),
            clock = get(),
        ) }
    single<EpisodeThumbnailResolver> { get<DefaultEpisodeThumbnailResolver>() }
    single<AnimeDetailsRepository> { get<YaniAnimeDetailsRepository>() }
    single<AnimeVideosRepository> { get<YaniAnimeVideosRepository>() }
    single<AnimeRecommendationsRepository> { get<YaniAnimeRecommendationsRepository>() }
    single<AnimeEpisodeMetadataRepository> { get<YaniAnimeEpisodeMetadataRepository>() }
    single<AnimeTrailersRelationsRepository> { get<YaniAnimeTrailersRelationsRepository>() }
    single<AnimeWatchProgressRepository> { get<DefaultAnimeWatchProgressRepository>() }
    single<YaniAnimeApi> { DetailsDataModule.provideYaniAnimeApi(clientProvider = get(), fallback = get()) }
}
