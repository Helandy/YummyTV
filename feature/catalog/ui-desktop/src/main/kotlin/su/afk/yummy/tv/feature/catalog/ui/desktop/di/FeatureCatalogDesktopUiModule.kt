package su.afk.yummy.tv.feature.catalog.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.IDesktopCatalogEntry
import su.afk.yummy.tv.feature.catalog.ui.desktop.navigator.CatalogDesktopNavRegistrar

val featureCatalogDesktopUiModule = module {
    factory { CatalogDesktopNavRegistrar() }
    factory<IDesktopCatalogEntry> { get<CatalogDesktopNavRegistrar>() }
}
