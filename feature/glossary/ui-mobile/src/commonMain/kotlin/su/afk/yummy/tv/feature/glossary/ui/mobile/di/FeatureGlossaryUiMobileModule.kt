package su.afk.yummy.tv.feature.glossary.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.glossary.IGlossaryNavigator
import su.afk.yummy.tv.feature.glossary.IMobileGlossaryEntry
import su.afk.yummy.tv.feature.glossary.ui.mobile.navigator.GlossaryNavRegistrar
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryNavigator

val featureGlossaryUiMobileModule = module {
    factory { GlossaryNavRegistrar() }
    factory { GlossaryNavigator() }
    factory<IMobileGlossaryEntry> { get<GlossaryNavRegistrar>() }
    single<IGlossaryNavigator> { get<GlossaryNavigator>() }
}
