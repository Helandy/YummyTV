package su.afk.yummy.tv.di.source.zetflix.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.zetflix.domain.usecase.ResolveZetflixStreamsUseCase

val sourceZetflixDomainModule = module {
    factory { ResolveZetflixStreamsUseCase(repository = get()) }
}
