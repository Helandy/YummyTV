package su.afk.yummy.tv.di.source.anidub.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.anidub.domain.usecase.ResolveAniDubStreamsUseCase

val sourceAnidubDomainModule = module {
    factory { ResolveAniDubStreamsUseCase(repository = get()) }
}
