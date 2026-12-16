package su.afk.yummy.tv.di.feature.catalog.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.IMobileCatalogEntry
import su.afk.yummy.tv.feature.catalog.mobile.navigator.CatalogNavRegistrar

val featureCatalogUiMobileModule = module {
    factory { CatalogNavRegistrar() }
    factory<IMobileCatalogEntry> { get<CatalogNavRegistrar>() }
}
