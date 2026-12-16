package su.afk.yummy.tv.feature.faq.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.faq.FaqViewModel

val featureFaqPresentationModule = module {
    factory { FaqViewModel(errorHandler = get(), retryStorage = get(), back = get<INavigationManager>()::back) }
}
