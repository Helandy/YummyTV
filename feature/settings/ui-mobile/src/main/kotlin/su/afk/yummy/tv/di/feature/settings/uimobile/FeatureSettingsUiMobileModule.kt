package su.afk.yummy.tv.di.feature.settings.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.IMobileSettingsEntry
import su.afk.yummy.tv.feature.settings.mobile.navigator.SettingsNavRegistrar

val featureSettingsUiMobileModule = module {
    factory { SettingsNavRegistrar() }
    factory<IMobileSettingsEntry> { get<SettingsNavRegistrar>() }
}
