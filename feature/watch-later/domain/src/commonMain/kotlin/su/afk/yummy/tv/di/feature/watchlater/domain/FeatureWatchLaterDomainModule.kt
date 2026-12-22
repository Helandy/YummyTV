package su.afk.yummy.tv.di.feature.watchlater.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.watchlater.usecase.AddWatchLaterEpisodeUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterEpisodesUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.RemoveWatchLaterEpisodeUseCase

val featureWatchLaterDomainModule = module {
    factory { AddWatchLaterEpisodeUseCase(repository = get(), clock = get()) }
    factory { ObserveWatchLaterEpisodesUseCase(repository = get()) }
    factory { ObserveWatchLaterUseCase(repository = get()) }
    factory { RemoveWatchLaterEpisodeUseCase(repository = get()) }
}
