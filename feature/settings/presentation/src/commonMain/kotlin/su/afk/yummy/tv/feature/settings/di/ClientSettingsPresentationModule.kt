package su.afk.yummy.tv.feature.settings.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.ReleaseHistoryViewModel

fun clientSettingsPresentationModule() = module {
    factory { ReleaseHistoryViewModel(get(named("appVersionName")), get(), get(), get()) }
    factory { ClientSettingsViewModel(get()) }
}
