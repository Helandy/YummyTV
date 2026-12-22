package su.afk.yummy.tv.feature.community.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.community.IDesktopCommunityEntry
import su.afk.yummy.tv.feature.community.ui.desktop.navigator.CommunityDesktopNavRegistrar

val featureCommunityDesktopUiModule = module {
    factory { CommunityDesktopNavRegistrar() }
    factory<IDesktopCommunityEntry> { get<CommunityDesktopNavRegistrar>() }
}
