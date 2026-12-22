package su.afk.yummy.tv.feature.details.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.details.IMobileDetailsEntry
import su.afk.yummy.tv.feature.details.ui.mobile.navigator.DetailsNavRegistrar

val featureDetailsUiMobileModule = module {
    factory { DetailsNavRegistrar() }
    factory<IMobileDetailsEntry> { get<DetailsNavRegistrar>() }
}
