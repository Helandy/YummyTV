package su.afk.yummy.tv.feature.pages.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.pages.IDesktopSitePagesEntry
import su.afk.yummy.tv.feature.pages.desktop.navigator.SitePagesDesktopNavRegistrar

val featurePagesDesktopUiModule = module {
    factory { SitePagesDesktopNavRegistrar() }
    factory<IDesktopSitePagesEntry> { get<SitePagesDesktopNavRegistrar>() }
}
