package su.afk.yummy.tv.feature.settings.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.IDesktopSettingsEntry
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.settings.ui.desktop.navigator.SettingsDesktopNavRegistrar
import su.afk.yummy.tv.feature.settings.navigator.SettingsNavigator

val featureSettingsDesktopUiModule = module {
    factory { SettingsDesktopNavRegistrar() }
    factory<IDesktopSettingsEntry> { get<SettingsDesktopNavRegistrar>() }
    factory { SettingsNavigator() }
    single<ISettingsNavigator> { get<SettingsNavigator>() }
}
