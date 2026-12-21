package su.afk.yummy.tv.feature.faq.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.faq.IDesktopFaqEntry
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.faq.ui.desktop.navigator.FaqDesktopNavRegistrar
import su.afk.yummy.tv.feature.faq.navigator.FaqNavigator

val featureFaqDesktopUiModule = module {
    factory { FaqDesktopNavRegistrar() }
    factory<IDesktopFaqEntry> { get<FaqDesktopNavRegistrar>() }
    factory { FaqNavigator() }
    single<IFaqNavigator> { get<FaqNavigator>() }
}
