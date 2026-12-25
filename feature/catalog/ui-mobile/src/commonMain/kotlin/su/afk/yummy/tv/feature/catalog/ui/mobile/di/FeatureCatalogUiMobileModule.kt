package su.afk.yummy.tv.feature.catalog.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.IMobileCatalogEntry
import su.afk.yummy.tv.feature.catalog.ui.mobile.navigator.CatalogNavRegistrar

val featureCatalogUiMobileModule = module {
    factory { CatalogNavRegistrar() }
    factory<IMobileCatalogEntry> { get<CatalogNavRegistrar>() }
}
