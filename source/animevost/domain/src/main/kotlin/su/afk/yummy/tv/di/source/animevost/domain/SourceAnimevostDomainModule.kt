package su.afk.yummy.tv.di.source.animevost.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.animevost.domain.usecase.ResolveAnimevostStreamsUseCase

val sourceAnimevostDomainModule = module {
    factory { ResolveAnimevostStreamsUseCase(repository = get()) }
}
