package su.afk.yummy.tv.feature.pages.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.pages.navigator.SitePagesNavigator

val featurePagesPresentationModule = module {
    factory { SitePagesViewModel(errorHandler = get(), retryStorage = get(), back = get<INavigationManager>()::back, getSitePage = get()) }
    factory { SitePagesNavigator() }
    single<ISitePagesNavigator> { get<SitePagesNavigator>() }
}
