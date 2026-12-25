package su.afk.yummy.tv.di.feature.pages.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.pages.usecase.GetSitePageUseCase

val featurePagesDomainModule = module {
    factory { GetSitePageUseCase(repository = get()) }
}
