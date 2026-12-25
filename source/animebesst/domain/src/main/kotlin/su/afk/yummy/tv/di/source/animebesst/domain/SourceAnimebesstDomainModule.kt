package su.afk.yummy.tv.di.source.animebesst.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.animebesst.domain.usecase.ResolveAnimebesstStreamsUseCase

val sourceAnimebesstDomainModule = module {
    factory { ResolveAnimebesstStreamsUseCase(repository = get()) }
}
