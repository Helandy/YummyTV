package su.afk.yummy.tv.di.source.ailiberty.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.ailiberty.domain.usecase.ResolveAiLibertyStreamsUseCase

val sourceAilibertyDomainModule = module {
    factory { ResolveAiLibertyStreamsUseCase(repository = get()) }
}
