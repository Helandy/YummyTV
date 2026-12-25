package su.afk.yummy.tv.feature.videodownload.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.videodownload.IDesktopVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator
import su.afk.yummy.tv.feature.videodownload.ui.desktop.navigator.VideoDownloadDesktopNavRegistrar
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadNavigator

val featureVideoDownloadDesktopUiModule = module {
    factory { VideoDownloadDesktopNavRegistrar() }
    factory<IDesktopVideoDownloadEntry> { get<VideoDownloadDesktopNavRegistrar>() }
    factory { VideoDownloadNavigator() }
    single<IVideoDownloadNavigator> { get<VideoDownloadNavigator>() }
}
