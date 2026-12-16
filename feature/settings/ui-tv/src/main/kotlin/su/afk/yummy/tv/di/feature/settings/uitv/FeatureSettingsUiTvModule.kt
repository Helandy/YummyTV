package su.afk.yummy.tv.di.feature.settings.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.ITvSettingsEntry
import su.afk.yummy.tv.feature.settings.tv.navigator.SettingsNavRegistrar

val featureSettingsUiTvModule = module {
    factory { SettingsNavRegistrar() }
    factory<ITvSettingsEntry> { get<SettingsNavRegistrar>() }
}
