package su.afk.yummy.tv.di.feature.player.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.ITvPlayerEntry
import su.afk.yummy.tv.feature.player.tv.navigator.PlayerNavRegistrar

val featurePlayerUiTvModule = module {
    factory { PlayerNavRegistrar() }
    factory<ITvPlayerEntry> { get<PlayerNavRegistrar>() }
}
