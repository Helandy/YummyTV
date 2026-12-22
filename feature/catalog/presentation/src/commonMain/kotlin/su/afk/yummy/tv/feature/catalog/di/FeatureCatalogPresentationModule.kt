package su.afk.yummy.tv.feature.catalog.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.feature.catalog.CatalogAnalytics
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.catalog.ICatalogNavigator
import su.afk.yummy.tv.feature.catalog.ICatalogSearchOpener
import su.afk.yummy.tv.feature.catalog.navigator.CatalogNavigator
import su.afk.yummy.tv.feature.catalog.navigator.CatalogSearchOpener
import su.afk.yummy.tv.feature.details.IDetailsNavigator

val featureCatalogPresentationModule = module {
    factory { CatalogAnalytics(tracker = get()) }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val searchOpener = get<ICatalogSearchOpener>()
        val appearance = get<AppearanceSettingsStore>()
        CatalogViewModel(
            errorHandler = get(),
            retryStorage = get(),
            openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            openRandomDetails = { nav.navigate(detailsNavigator.getRandomDetailsDest(it)) },
            getSearchFilterOptions = get(),
            getRandomAnime = get(),
            search = get(),
            getCachedSearchPage = get(),
            analytics = get(),
            searchSettings = get(),
            accountSettingsStore = get(),
            searchFocusPending = searchOpener.isSearchFocusPending,
            consumeSearchFocus = searchOpener::consumeSearchFocus,
            observeSearchHistory = get(),
            addSearchHistoryQuery = get(),
            clearSearchHistory = get(),
            showTitleYear = appearance.showCatalogTitleYear,
            titleLayout = appearance.titleCardLayout,
        )
    }
    factory { CatalogNavigator() }
    single { CatalogSearchOpener(nav = get()) }
    single<ICatalogNavigator> { get<CatalogNavigator>() }
    single<ICatalogSearchOpener> { get<CatalogSearchOpener>() }
}
