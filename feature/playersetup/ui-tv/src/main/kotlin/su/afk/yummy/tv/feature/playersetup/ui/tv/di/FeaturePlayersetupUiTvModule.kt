package su.afk.yummy.tv.feature.playersetup.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.playersetup.navigator.ITvPlayerSetupEntry
import su.afk.yummy.tv.feature.playersetup.ui.tv.navigator.PlayerSetupTvNavRegistrar

val featurePlayersetupUiTvModule = module {
    factory { PlayerSetupTvNavRegistrar() }
    factory<ITvPlayerSetupEntry> { get<PlayerSetupTvNavRegistrar>() }
}
