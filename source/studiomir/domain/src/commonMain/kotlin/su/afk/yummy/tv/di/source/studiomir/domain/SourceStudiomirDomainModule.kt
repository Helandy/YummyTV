package su.afk.yummy.tv.di.source.studiomir.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.studiomir.domain.usecase.ResolveStudioMirStreamsUseCase

val sourceStudiomirDomainModule = module {
    factory { ResolveStudioMirStreamsUseCase(repository = get()) }
}
