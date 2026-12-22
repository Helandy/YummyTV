package su.afk.yummy.tv.feature.settings.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.ITvSettingsEntry
import su.afk.yummy.tv.feature.settings.ui.tv.navigator.SettingsNavRegistrar

val featureSettingsUiTvModule = module {
    factory { SettingsNavRegistrar() }
    factory<ITvSettingsEntry> { get<SettingsNavRegistrar>() }
}
