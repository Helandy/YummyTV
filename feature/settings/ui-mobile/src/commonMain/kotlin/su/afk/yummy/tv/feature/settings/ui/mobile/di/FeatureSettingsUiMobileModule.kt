package su.afk.yummy.tv.feature.settings.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.IMobileSettingsEntry
import su.afk.yummy.tv.feature.settings.ui.mobile.navigator.SettingsNavRegistrar

val featureSettingsUiMobileModule = module {
    factory { SettingsNavRegistrar() }
    factory<IMobileSettingsEntry> { get<SettingsNavRegistrar>() }
}
