package su.afk.yummy.tv.di.feature.update.domain

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.update.usecase.GetLatestAppReleaseUseCase
import su.afk.yummy.tv.domain.update.usecase.ObserveUpdateDownloadUseCase
import su.afk.yummy.tv.domain.update.usecase.StartUpdateDownloadUseCase

val releaseHistoryDomainModule = module {
    factory { GetAppReleaseHistoryUseCase(updateRepository = get()) }
}

val featureUpdateDomainModule = module {
    includes(releaseHistoryDomainModule)
    factory { CheckAppUpdateUseCase(latest = get(), prefetch = get(), current = get(named("appVersionName"))) }
    factory { GetLatestAppReleaseUseCase(updateRepository = get()) }
    factory { ObserveUpdateDownloadUseCase(repository = get()) }
    factory { StartUpdateDownloadUseCase(repository = get()) }
}
