package su.afk.yummy.tv.feature.glossary.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.glossary.GlossaryViewModel

val featureGlossaryPresentationModule = module {
    factory { GlossaryViewModel(errorHandler = get(), retryStorage = get(), back = get<INavigationManager>()::back) }
}
