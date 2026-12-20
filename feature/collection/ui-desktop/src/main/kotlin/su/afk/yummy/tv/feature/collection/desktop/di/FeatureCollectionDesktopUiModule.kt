package su.afk.yummy.tv.feature.collection.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.collection.IDesktopCollectionEntry
import su.afk.yummy.tv.feature.collection.desktop.navigator.CollectionDesktopNavRegistrar
import su.afk.yummy.tv.feature.collection.navigator.CollectionNavigator

val featureCollectionDesktopUiModule = module {
    factory { CollectionDesktopNavRegistrar() }
    factory<IDesktopCollectionEntry> { get<CollectionDesktopNavRegistrar>() }
    factory { CollectionNavigator() }
    single<ICollectionNavigator> { get<CollectionNavigator>() }
}
