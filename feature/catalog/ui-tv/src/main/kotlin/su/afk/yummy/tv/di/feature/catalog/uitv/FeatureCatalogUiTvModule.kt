package su.afk.yummy.tv.di.feature.catalog.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.ITvCatalogEntry
import su.afk.yummy.tv.feature.catalog.tv.navigator.CatalogNavRegistrar

val featureCatalogUiTvModule = module {
    factory { CatalogNavRegistrar() }
    factory<ITvCatalogEntry> { get<CatalogNavRegistrar>() }
}
