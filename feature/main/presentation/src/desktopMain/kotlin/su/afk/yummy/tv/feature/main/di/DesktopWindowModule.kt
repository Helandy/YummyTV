package su.afk.yummy.tv.feature.main.di

import su.afk.yummy.tv.feature.main.desktop.handler.DesktopEpisodeNoticeHandler
import org.koin.dsl.module
import su.afk.yummy.tv.feature.main.desktop.DesktopWindowViewModel

fun desktopWindowModule() = module {
    factory { DesktopWindowViewModel(get(), get(), get()) }
    factory { DesktopEpisodeNoticeHandler(get(), get(), get(), get(), get(), get(), get(), get()) }
}
