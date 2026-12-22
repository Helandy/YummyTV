package su.afk.yummy.tv.di.source.anilibria.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.anilibria.domain.usecase.ResolveAniLibriaStreamsUseCase

val sourceAnilibriaDomainModule = module {
    factory { ResolveAniLibriaStreamsUseCase(repository = get()) }
}
