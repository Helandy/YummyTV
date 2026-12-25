package su.afk.yummy.tv.feature.player.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.IMobilePlayerEntry
import su.afk.yummy.tv.feature.player.ui.mobile.navigator.PlayerNavRegistrar

val featurePlayerUiMobileModule = module {
    factory { PlayerNavRegistrar() }
    factory<IMobilePlayerEntry> { get<PlayerNavRegistrar>() }
}
