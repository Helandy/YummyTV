package su.afk.yummy.tv.di.feature.catalog.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.catalog.usecase.AddSearchHistoryQueryUseCase
import su.afk.yummy.tv.domain.catalog.usecase.ClearSearchHistoryUseCase
import su.afk.yummy.tv.domain.catalog.usecase.GetCachedSearchPageUseCase
import su.afk.yummy.tv.domain.catalog.usecase.GetRandomAnimeUseCase
import su.afk.yummy.tv.domain.catalog.usecase.GetSearchFilterOptionsUseCase
import su.afk.yummy.tv.domain.catalog.usecase.ObserveSearchHistoryUseCase
import su.afk.yummy.tv.domain.catalog.usecase.SearchUseCase

val featureCatalogDomainModule = module {
    factory { AddSearchHistoryQueryUseCase(repository = get()) }
    factory { ClearSearchHistoryUseCase(repository = get()) }
    factory { GetCachedSearchPageUseCase(repository = get()) }
    factory { GetRandomAnimeUseCase(repository = get()) }
    factory { GetSearchFilterOptionsUseCase(repository = get()) }
    factory { ObserveSearchHistoryUseCase(repository = get()) }
    factory { SearchUseCase(repository = get()) }
}
