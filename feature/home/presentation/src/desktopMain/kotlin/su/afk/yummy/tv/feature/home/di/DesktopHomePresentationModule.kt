package su.afk.yummy.tv.feature.home.di

import org.koin.dsl.module

private object NoOpHomePreviewChannelBridge : HomePreviewChannelBridge

val desktopHomePresentationModule = module {
    factory<HomePreviewChannelBridge> { NoOpHomePreviewChannelBridge }
}
