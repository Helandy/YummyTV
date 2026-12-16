package su.afk.yummy.tv.di.feature.playersetup.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.playersetup.mobile.navigator.PlayerSetupMobileNavRegistrar
import su.afk.yummy.tv.feature.playersetup.navigator.IMobilePlayerSetupEntry

val featurePlayersetupUiMobileModule = module {
    factory { PlayerSetupMobileNavRegistrar() }
    factory<IMobilePlayerSetupEntry> { get<PlayerSetupMobileNavRegistrar>() }
}
