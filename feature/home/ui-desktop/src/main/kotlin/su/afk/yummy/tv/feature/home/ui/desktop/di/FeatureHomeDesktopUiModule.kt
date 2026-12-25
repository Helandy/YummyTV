package su.afk.yummy.tv.feature.home.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.IDesktopHomeEntry
import su.afk.yummy.tv.feature.home.IHomeNavigator
import su.afk.yummy.tv.feature.home.ui.desktop.navigator.HomeDesktopNavRegistrar
import su.afk.yummy.tv.feature.home.navigator.HomeNavigator

val featureHomeDesktopUiModule = module {
    factory { HomeDesktopNavRegistrar() }
    factory<IDesktopHomeEntry> { get<HomeDesktopNavRegistrar>() }
    factory { HomeNavigator() }
    single<IHomeNavigator> { get<HomeNavigator>() }
}
