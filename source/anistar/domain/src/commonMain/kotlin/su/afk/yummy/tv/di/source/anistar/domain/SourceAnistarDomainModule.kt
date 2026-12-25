package su.afk.yummy.tv.di.source.anistar.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.anistar.domain.usecase.GetAnistarEpisodesUseCase
import su.afk.yummy.tv.source.anistar.domain.usecase.ResolveAnistarStreamsUseCase

val sourceAnistarDomainModule = module {
    factory { GetAnistarEpisodesUseCase() }
    factory { ResolveAnistarStreamsUseCase(repository = get()) }
}
