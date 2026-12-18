package su.afk.yummy.tv.feature.main.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.main.desktop.DesktopWindowViewModel

fun desktopWindowModule() = module {
    factory { DesktopWindowViewModel(get(), get()) }
}
