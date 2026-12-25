package su.afk.yummy.tv.di.source.moon.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.moon.domain.usecase.ResolveMoonStreamsUseCase

val sourceMoonDomainModule = module {
    factory { ResolveMoonStreamsUseCase(repository = get()) }
}
