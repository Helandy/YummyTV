package su.afk.yummy.tv.di.feature.details.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.usecase.FetchAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeFramesUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeInfoUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeRecommendationsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeRelationUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeTmdbImagesUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeTrailersUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetCachedAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetMeaningfulAnimeProgressUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeEpisodeFlagsUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeWatchProgressUseCase
import su.afk.yummy.tv.domain.anime.usecase.RefreshAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.SetAnimeRecommendationIgnoredUseCase
import su.afk.yummy.tv.domain.anime.usecase.VoteAnimeRecommendationUseCase

val featureDetailsDomainModule = module {
    factory { FetchAnimeVideosUseCase(repository = get()) }
    factory { GetAnimeDetailsUseCase(animeRepository = get()) }
    factory { GetAnimeEpisodeFramesUseCase(animeRepository = get()) }
    factory { GetAnimeEpisodeInfoUseCase(animeRepository = get()) }
    factory { GetAnimeRecommendationsUseCase(repo = get()) }
    factory { GetAnimeRelationUseCase(repository = get()) }
    factory { GetAnimeTmdbImagesUseCase(animeRepository = get()) }
    factory { GetAnimeTrailersUseCase(repo = get()) }
    factory { GetAnimeVideosUseCase(repository = get()) }
    factory { GetCachedAnimeVideosUseCase(repository = get()) }
    factory { ObserveAnimeEpisodeFlagsUseCase(animeRepository = get()) }
    factory { ObserveAnimeVideosUseCase(repository = get()) }
    factory { GetMeaningfulAnimeProgressUseCase(get()) }
    factory { ObserveAnimeWatchProgressUseCase(repository = get()) }
    factory { RefreshAnimeVideosUseCase(repository = get()) }
    factory { SetAnimeRecommendationIgnoredUseCase(repository = get()) }
    factory { VoteAnimeRecommendationUseCase(repository = get()) }
}
