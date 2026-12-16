package su.afk.yummy.tv.di.feature.home.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.home.ITvHomeEntry
import su.afk.yummy.tv.feature.home.tv.navigator.HomeNavRegistrar

val featureHomeUiTvModule = module {
    factory { HomeNavRegistrar() }
    factory<ITvHomeEntry> { get<HomeNavRegistrar>() }
}
