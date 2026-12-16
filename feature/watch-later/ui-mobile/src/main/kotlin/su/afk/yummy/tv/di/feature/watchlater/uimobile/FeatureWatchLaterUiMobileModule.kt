package su.afk.yummy.tv.di.feature.watchlater.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.watchlater.IMobileWatchLaterEntry
import su.afk.yummy.tv.feature.watchlater.mobile.navigator.WatchLaterNavRegistrar

val featureWatchLaterUiMobileModule = module {
    factory { WatchLaterNavRegistrar() }
    factory<IMobileWatchLaterEntry> { get<WatchLaterNavRegistrar>() }
}
