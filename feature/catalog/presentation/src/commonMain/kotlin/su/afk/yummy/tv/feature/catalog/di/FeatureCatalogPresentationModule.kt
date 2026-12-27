package su.afk.yummy.tv.feature.catalog.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.CatalogAnalytics
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.ICatalogNavigator
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.catalog.navigator.CatalogNavigator
import su.afk.yummy.tv.feature.catalog.navigator.CatalogSearchOpener

val featureCatalogPresentationModule = module {
    factory { CatalogAnalytics(tracker = get()) }
    factory {
        CatalogViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            getSearchFilterOptions = get(),
            getRandomAnime = get(),
            search = get(),
            getCachedSearchPage = get(),
            analytics = get(),
            searchSettings = get(),
            accountSettingsStore = get(),
            searchOpener = get(),
            observeSearchHistory = get(),
            addSearchHistoryQuery = get(),
            clearSearchHistory = get(),
            appearanceSettings = get(),
        )
    }
    factory { CatalogNavigator() }
    single { CatalogSearchOpener(nav = get()) }
    single<ICatalogNavigator> { get<CatalogNavigator>() }
    single<ICatalogSearchOpener> { get<CatalogSearchOpener>() }
}
