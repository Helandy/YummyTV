package su.afk.yummy.tv.di.source.ashdi.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.ashdi.domain.usecase.ResolveAshdiStreamsUseCase

val sourceAshdiDomainModule = module {
    factory { ResolveAshdiStreamsUseCase(repository = get()) }
}
