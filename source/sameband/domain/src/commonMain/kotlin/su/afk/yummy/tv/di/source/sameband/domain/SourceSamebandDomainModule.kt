package su.afk.yummy.tv.di.source.sameband.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.sameband.domain.usecase.ListSamebandEpisodesUseCase
import su.afk.yummy.tv.source.sameband.domain.usecase.ResolveSamebandStreamsUseCase

val sourceSamebandDomainModule = module {
    factory { ListSamebandEpisodesUseCase(repository = get()) }
    factory { ResolveSamebandStreamsUseCase(repository = get()) }
}
