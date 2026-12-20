package su.afk.yummy.tv.feature.community.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.community.IDesktopCommunityEntry
import su.afk.yummy.tv.feature.community.desktop.navigator.CommunityDesktopNavRegistrar

val featureCommunityDesktopUiModule = module {
    factory { CommunityDesktopNavRegistrar() }
    factory<IDesktopCommunityEntry> { get<CommunityDesktopNavRegistrar>() }
}
