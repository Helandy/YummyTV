package su.afk.yummy.tv.feature.player.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.IDesktopPlayerEntry
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.ui.desktop.navigator.PlayerDesktopNavRegistrar
import su.afk.yummy.tv.feature.player.navigator.PlayerNavigator

val featurePlayerDesktopUiModule = module {
    factory { PlayerDesktopNavRegistrar() }
    factory<IDesktopPlayerEntry> { get<PlayerDesktopNavRegistrar>() }
    factory { PlayerNavigator() }
    single<IPlayerNavigator> { get<PlayerNavigator>() }
}
