package su.afk.yummy.tv.di.feature.faq.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.faq.IMobileFaqEntry
import su.afk.yummy.tv.feature.faq.mobile.navigator.FaqNavRegistrar
import su.afk.yummy.tv.feature.faq.navigator.FaqNavigator

val featureFaqUiMobileModule = module {
    factory { FaqNavRegistrar() }
    factory { FaqNavigator() }
    factory<IMobileFaqEntry> { get<FaqNavRegistrar>() }
    single<IFaqNavigator> { get<FaqNavigator>() }
}
