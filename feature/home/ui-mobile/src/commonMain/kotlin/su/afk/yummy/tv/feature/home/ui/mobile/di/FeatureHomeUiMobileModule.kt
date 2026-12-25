package su.afk.yummy.tv.feature.home.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.IMobileHomeEntry
import su.afk.yummy.tv.feature.home.ui.mobile.navigator.HomeNavRegistrar

val featureHomeUiMobileModule = module {
    factory { HomeNavRegistrar() }
    factory<IMobileHomeEntry> { get<HomeNavRegistrar>() }
}
