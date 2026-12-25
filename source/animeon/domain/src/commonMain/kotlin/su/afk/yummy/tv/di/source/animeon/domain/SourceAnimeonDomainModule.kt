package su.afk.yummy.tv.di.source.animeon.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.animeon.domain.usecase.ResolveAnimeOnStreamsUseCase

val sourceAnimeonDomainModule = module {
    factory { ResolveAnimeOnStreamsUseCase(repository = get()) }
}
