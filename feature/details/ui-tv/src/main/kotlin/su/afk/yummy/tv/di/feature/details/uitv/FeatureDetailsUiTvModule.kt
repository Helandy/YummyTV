package su.afk.yummy.tv.di.feature.details.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.details.ITvDetailsEntry
import su.afk.yummy.tv.feature.details.tv.navigator.DetailsNavRegistrar

val featureDetailsUiTvModule = module {
    factory { DetailsNavRegistrar() }
    factory<ITvDetailsEntry> { get<DetailsNavRegistrar>() }
}
