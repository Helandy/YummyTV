package su.afk.yummy.tv.feature.update.ui.common.android.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.ui.common.android.navigator.UpdateNavRegistrar

val featureUpdateUiModule = module {
    factory { UpdateNavRegistrar() }
    factory<IUpdateEntry> { get<UpdateNavRegistrar>() }
}
