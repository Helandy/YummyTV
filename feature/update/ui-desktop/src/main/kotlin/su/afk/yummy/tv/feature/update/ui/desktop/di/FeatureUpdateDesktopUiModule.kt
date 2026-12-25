package su.afk.yummy.tv.feature.update.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.update.ui.desktop.navigator.UpdateDesktopNavRegistrar
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry

val featureUpdateDesktopUiModule = module {
    factory { UpdateDesktopNavRegistrar() }
    factory<IUpdateEntry> { get<UpdateDesktopNavRegistrar>() }
}
