package su.afk.yummy.tv.di.source.fenix.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.fenix.domain.usecase.ResolveFenixStreamsUseCase

val sourceFenixDomainModule = module {
    factory { ResolveFenixStreamsUseCase(repository = get()) }
}
