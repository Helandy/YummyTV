package su.afk.yummy.tv.di.feature.details.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.details.IMobileDetailsEntry
import su.afk.yummy.tv.feature.details.mobile.navigator.DetailsNavRegistrar

val featureDetailsUiMobileModule = module {
    factory { DetailsNavRegistrar() }
    factory<IMobileDetailsEntry> { get<DetailsNavRegistrar>() }
}
