package su.afk.yummy.tv.di.feature.playersetup.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.playersetup.navigator.ITvPlayerSetupEntry
import su.afk.yummy.tv.feature.playersetup.tv.navigator.PlayerSetupTvNavRegistrar

val featurePlayersetupUiTvModule = module {
    factory { PlayerSetupTvNavRegistrar() }
    factory<ITvPlayerSetupEntry> { get<PlayerSetupTvNavRegistrar>() }
}
