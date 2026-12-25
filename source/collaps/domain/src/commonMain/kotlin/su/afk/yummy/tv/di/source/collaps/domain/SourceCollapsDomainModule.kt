package su.afk.yummy.tv.di.source.collaps.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.collaps.domain.usecase.ResolveCollapsStreamsUseCase

val sourceCollapsDomainModule = module {
    factory { ResolveCollapsStreamsUseCase(repository = get()) }
}
