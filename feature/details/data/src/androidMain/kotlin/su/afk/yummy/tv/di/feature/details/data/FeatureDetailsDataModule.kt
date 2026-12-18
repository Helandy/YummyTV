package su.afk.yummy.tv.di.feature.details.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.data.details.thumbnail.DefaultEpisodeThumbnailResolver
import su.afk.yummy.tv.data.details.thumbnail.TmdbEpisodePreviews

val featureDetailsDataModule = module {
    includes(featureDetailsCommonDataModule)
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
}
