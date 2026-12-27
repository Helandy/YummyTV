package su.afk.yummy.tv.feature.player.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.IDesktopPlayerEntry
import su.afk.yummy.tv.feature.player.ui.desktop.navigator.PlayerDesktopNavRegistrar

val featurePlayerDesktopUiModule = module {
    factory { PlayerDesktopNavRegistrar() }
    factory<IDesktopPlayerEntry> { get<PlayerDesktopNavRegistrar>() }
}
