package su.afk.yummy.tv.di.source.amedia.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.amedia.domain.usecase.GetAmediaEpisodesUseCase
import su.afk.yummy.tv.source.amedia.domain.usecase.ResolveAmediaStreamsUseCase

val sourceAmediaDomainModule = module {
    factory { GetAmediaEpisodesUseCase() }
    factory { ResolveAmediaStreamsUseCase(repository = get()) }
}
