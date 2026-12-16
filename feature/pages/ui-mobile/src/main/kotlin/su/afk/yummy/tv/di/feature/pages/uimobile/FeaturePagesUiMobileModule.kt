package su.afk.yummy.tv.di.feature.pages.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.pages.IMobileSitePagesEntry
import su.afk.yummy.tv.feature.pages.mobile.navigator.SitePagesNavRegistrar

val featurePagesUiMobileModule = module {
    factory { SitePagesNavRegistrar() }
    factory<IMobileSitePagesEntry> { get<SitePagesNavRegistrar>() }
}
