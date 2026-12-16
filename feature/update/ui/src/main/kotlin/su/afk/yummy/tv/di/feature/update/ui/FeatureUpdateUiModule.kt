package su.afk.yummy.tv.di.feature.update.ui

import org.koin.dsl.module
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.ui.navigator.UpdateNavRegistrar

val featureUpdateUiModule = module {
    factory { UpdateNavRegistrar() }
    factory<IUpdateEntry> { get<UpdateNavRegistrar>() }
}
