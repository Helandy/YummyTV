package su.afk.yummy.tv.di.feature.community.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.community.IMobileCommunityEntry
import su.afk.yummy.tv.feature.community.mobile.navigator.CommunityNavRegistrar

val featureCommunityUiMobileModule = module {
    factory { CommunityNavRegistrar() }
    factory<IMobileCommunityEntry> { get<CommunityNavRegistrar>() }
}
