package su.afk.yummy.tv.feature.settings.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel

fun clientSettingsPresentationModule() = module {
    factory { ClientSettingsViewModel(get()) }
}
