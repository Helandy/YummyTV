package su.afk.yummy.tv.feature.community.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.community.IMobileCommunityEntry
import su.afk.yummy.tv.feature.community.ui.mobile.navigator.CommunityNavRegistrar

val featureCommunityUiMobileModule = module {
    factory { CommunityNavRegistrar() }
    factory<IMobileCommunityEntry> { get<CommunityNavRegistrar>() }
}
