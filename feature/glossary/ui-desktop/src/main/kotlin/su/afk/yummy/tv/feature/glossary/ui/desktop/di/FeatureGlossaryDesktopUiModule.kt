package su.afk.yummy.tv.feature.glossary.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.glossary.IDesktopGlossaryEntry
import su.afk.yummy.tv.feature.glossary.IGlossaryNavigator
import su.afk.yummy.tv.feature.glossary.ui.desktop.navigator.GlossaryDesktopNavRegistrar
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryNavigator

val featureGlossaryDesktopUiModule = module {
    factory { GlossaryDesktopNavRegistrar() }
    factory<IDesktopGlossaryEntry> { get<GlossaryDesktopNavRegistrar>() }
    factory { GlossaryNavigator() }
    single<IGlossaryNavigator> { get<GlossaryNavigator>() }
}
