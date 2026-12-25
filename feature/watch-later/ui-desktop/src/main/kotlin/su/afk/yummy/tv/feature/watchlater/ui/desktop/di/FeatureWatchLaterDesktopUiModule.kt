package su.afk.yummy.tv.feature.watchlater.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.watchlater.IDesktopWatchLaterEntry
import su.afk.yummy.tv.feature.watchlater.ui.desktop.navigator.WatchLaterDesktopNavRegistrar

val featureWatchLaterDesktopUiModule = module {
    factory { WatchLaterDesktopNavRegistrar() }
    factory<IDesktopWatchLaterEntry> { get<WatchLaterDesktopNavRegistrar>() }
}
