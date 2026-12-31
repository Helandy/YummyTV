package su.afk.yummy.tv.feature.playersetup.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.playersetup.navigator.IMobilePlayerSetupEntry
import su.afk.yummy.tv.feature.playersetup.ui.mobile.navigator.PlayerSetupMobileNavRegistrar

val featurePlayersetupUiMobileModule = module {
    factory { PlayerSetupMobileNavRegistrar() }
    factory<IMobilePlayerSetupEntry> { get<PlayerSetupMobileNavRegistrar>() }
}
