package su.afk.yummy.tv.feature.catalog.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.ITvCatalogEntry
import su.afk.yummy.tv.feature.catalog.ui.tv.navigator.CatalogNavRegistrar

val featureCatalogUiTvModule = module {
    factory { CatalogNavRegistrar() }
    factory<ITvCatalogEntry> { get<CatalogNavRegistrar>() }
}
