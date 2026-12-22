package su.afk.yummy.tv.feature.pages.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.pages.IMobileSitePagesEntry
import su.afk.yummy.tv.feature.pages.ui.mobile.navigator.SitePagesNavRegistrar

val featurePagesUiMobileModule = module {
    factory { SitePagesNavRegistrar() }
    factory<IMobileSitePagesEntry> { get<SitePagesNavRegistrar>() }
}
