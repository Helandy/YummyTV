package su.afk.yummy.tv.di.feature.schedule.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.schedule.usecase.GetAnimeScheduleUseCase

val featureScheduleDomainModule = module {
    factory { GetAnimeScheduleUseCase(repository = get()) }
}
