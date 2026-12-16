package su.afk.yummy.tv.di.feature.home.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.home.usecase.GetCachedHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.GetHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.GetRecentlyAiredScheduleUseCase
import su.afk.yummy.tv.domain.home.usecase.MigrateContinueWatchingProgressUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveHomeContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveLibraryNewEpisodeAnimeIdsUseCase
import su.afk.yummy.tv.domain.home.usecase.ObserveWatchedEpisodesUseCase
import su.afk.yummy.tv.domain.home.usecase.RefreshHomeFeedUseCase
import su.afk.yummy.tv.domain.home.usecase.RefreshRemoteContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.RemoveCachedContinueWatchingUseCase
import su.afk.yummy.tv.domain.home.usecase.SelectLibraryEpisodePushesUseCase

val featureHomeDomainModule = module {
    factory { GetCachedHomeFeedUseCase(homeFeedRepository = get()) }
    factory { GetHomeFeedUseCase(homeFeedRepository = get()) }
    factory { GetRecentlyAiredScheduleUseCase(getSchedule = get()) }
    factory { MigrateContinueWatchingProgressUseCase(repository = get()) }
    factory { ObserveContinueWatchingUseCase(homeFeedRepository = get()) }
    factory { ObserveHomeContinueWatchingUseCase(homeFeedRepository = get(), remoteRepository = get()) }
    factory { ObserveLibraryNewEpisodeAnimeIdsUseCase(observeLibraryItems = get()) }
    factory { ObserveWatchedEpisodesUseCase(repository = get()) }
    factory { RefreshHomeFeedUseCase(homeFeedRepository = get()) }
    factory { RefreshRemoteContinueWatchingUseCase(remoteRepository = get()) }
    factory { RemoveCachedContinueWatchingUseCase(homeFeedRepository = get()) }
    factory { SelectLibraryEpisodePushesUseCase() }
}
