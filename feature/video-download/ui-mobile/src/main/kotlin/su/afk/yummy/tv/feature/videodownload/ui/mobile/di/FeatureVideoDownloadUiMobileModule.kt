package su.afk.yummy.tv.feature.videodownload.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.videodownload.IMobileVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.ui.mobile.navigator.VideoDownloadNavRegistrar

val featureVideoDownloadUiMobileModule = module {
    factory { VideoDownloadNavRegistrar() }
    factory<IMobileVideoDownloadEntry> { get<VideoDownloadNavRegistrar>() }
}
