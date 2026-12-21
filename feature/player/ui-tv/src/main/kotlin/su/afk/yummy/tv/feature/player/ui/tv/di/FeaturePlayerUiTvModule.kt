package su.afk.yummy.tv.feature.player.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.ITvPlayerEntry
import su.afk.yummy.tv.feature.player.ui.tv.navigator.PlayerNavRegistrar

val featurePlayerUiTvModule = module {
    factory { PlayerNavRegistrar() }
    factory<ITvPlayerEntry> { get<PlayerNavRegistrar>() }
}
