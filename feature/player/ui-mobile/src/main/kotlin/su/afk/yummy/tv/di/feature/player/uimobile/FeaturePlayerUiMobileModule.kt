package su.afk.yummy.tv.di.feature.player.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.IMobilePlayerEntry
import su.afk.yummy.tv.feature.player.mobile.navigator.PlayerNavRegistrar

val featurePlayerUiMobileModule = module {
    factory { PlayerNavRegistrar() }
    factory<IMobilePlayerEntry> { get<PlayerNavRegistrar>() }
}
