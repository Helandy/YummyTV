package su.afk.yummy.tv.di.source.aniboom.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.aniboom.domain.usecase.ResolveAniboomStreamsUseCase

val sourceAniboomDomainModule = module {
    factory { ResolveAniboomStreamsUseCase(repository = get()) }
}
