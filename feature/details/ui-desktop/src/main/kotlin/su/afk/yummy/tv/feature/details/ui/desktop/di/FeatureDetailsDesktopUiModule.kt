package su.afk.yummy.tv.feature.details.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.details.IDesktopDetailsEntry
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.ui.desktop.navigator.DetailsDesktopNavRegistrar
import su.afk.yummy.tv.feature.details.navigator.DetailsNavigator

val featureDetailsDesktopUiModule = module {
    factory { DetailsDesktopNavRegistrar() }
    factory<IDesktopDetailsEntry> { get<DetailsDesktopNavRegistrar>() }
    factory { DetailsNavigator() }
    single<IDetailsNavigator> { get<DetailsNavigator>() }
}
