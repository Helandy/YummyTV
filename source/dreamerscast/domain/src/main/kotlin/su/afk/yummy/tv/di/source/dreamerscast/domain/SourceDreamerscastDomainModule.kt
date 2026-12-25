package su.afk.yummy.tv.di.source.dreamerscast.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.dreamerscast.domain.usecase.ResolveDreamerscastStreamsUseCase

val sourceDreamerscastDomainModule = module {
    factory { ResolveDreamerscastStreamsUseCase(repository = get()) }
}
