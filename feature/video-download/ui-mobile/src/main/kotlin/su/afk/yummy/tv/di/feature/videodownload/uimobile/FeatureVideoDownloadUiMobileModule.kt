package su.afk.yummy.tv.di.feature.videodownload.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.videodownload.IMobileVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.mobile.navigator.VideoDownloadNavRegistrar

val featureVideoDownloadUiMobileModule = module {
    factory { VideoDownloadNavRegistrar() }
    factory<IMobileVideoDownloadEntry> { get<VideoDownloadNavRegistrar>() }
}
