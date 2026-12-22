package su.afk.yummy.tv.feature.home.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.ITvHomeEntry
import su.afk.yummy.tv.feature.home.ui.tv.navigator.HomeNavRegistrar

val featureHomeUiTvModule = module {
    factory { HomeNavRegistrar() }
    factory<ITvHomeEntry> { get<HomeNavRegistrar>() }
}
