package su.afk.yummy.tv.di.source.availability.domain

import org.koin.dsl.module
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase

val sourceAvailabilityDomainModule = module {
    factory { FindSourceAvailabilityUseCase(repository = get()) }
}
