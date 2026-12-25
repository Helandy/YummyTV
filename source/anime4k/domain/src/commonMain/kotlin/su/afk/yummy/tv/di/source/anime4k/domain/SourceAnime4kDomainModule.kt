package su.afk.yummy.tv.di.source.anime4k.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.anime4k.domain.usecase.GetAnime4kTitleUseCase
import su.afk.yummy.tv.source.anime4k.domain.usecase.ResolveAnime4kStreamsUseCase

val sourceAnime4kDomainModule = module {
    factory { GetAnime4kTitleUseCase(repository = get()) }
    factory { ResolveAnime4kStreamsUseCase(repository = get()) }
}
