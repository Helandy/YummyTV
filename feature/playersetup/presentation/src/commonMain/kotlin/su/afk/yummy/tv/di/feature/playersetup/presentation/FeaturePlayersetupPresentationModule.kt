package su.afk.yummy.tv.di.feature.playersetup.presentation

import org.koin.dsl.module
import su.afk.yummy.tv.feature.playersetup.PlayerSetupViewModel
import su.afk.yummy.tv.feature.playersetup.handler.PlayerSetupSettingsHandler

val featurePlayersetupPresentationModule = module {
    factory {
        PlayerSetupViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            settingsHandler = get(),
            settingsNavigator = get(),
        )
    }
    factory { PlayerSetupSettingsHandler(store = get(), accountStore = get()) }
}
