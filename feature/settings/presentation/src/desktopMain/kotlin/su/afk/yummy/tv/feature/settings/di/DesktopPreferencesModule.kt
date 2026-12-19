package su.afk.yummy.tv.feature.settings.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel

fun desktopPreferencesPresentationModule() = module {
    factory { DesktopPreferencesViewModel(get(), get(), get()) }
}
