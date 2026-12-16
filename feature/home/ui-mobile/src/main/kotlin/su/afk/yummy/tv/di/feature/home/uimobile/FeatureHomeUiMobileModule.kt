package su.afk.yummy.tv.di.feature.home.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.IMobileHomeEntry
import su.afk.yummy.tv.feature.home.mobile.navigator.HomeNavRegistrar

val featureHomeUiMobileModule = module {
    factory { HomeNavRegistrar() }
    factory<IMobileHomeEntry> { get<HomeNavRegistrar>() }
}
