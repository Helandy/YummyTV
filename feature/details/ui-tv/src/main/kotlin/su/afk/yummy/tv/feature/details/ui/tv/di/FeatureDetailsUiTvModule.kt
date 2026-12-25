package su.afk.yummy.tv.feature.details.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.details.ITvDetailsEntry
import su.afk.yummy.tv.feature.details.ui.tv.navigator.DetailsNavRegistrar

val featureDetailsUiTvModule = module {
    factory { DetailsNavRegistrar() }
    factory<ITvDetailsEntry> { get<DetailsNavRegistrar>() }
}
