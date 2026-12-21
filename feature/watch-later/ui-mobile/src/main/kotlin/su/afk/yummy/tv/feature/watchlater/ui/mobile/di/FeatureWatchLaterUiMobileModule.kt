package su.afk.yummy.tv.feature.watchlater.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.watchlater.IMobileWatchLaterEntry
import su.afk.yummy.tv.feature.watchlater.ui.mobile.navigator.WatchLaterNavRegistrar

val featureWatchLaterUiMobileModule = module {
    factory { WatchLaterNavRegistrar() }
    factory<IMobileWatchLaterEntry> { get<WatchLaterNavRegistrar>() }
}
