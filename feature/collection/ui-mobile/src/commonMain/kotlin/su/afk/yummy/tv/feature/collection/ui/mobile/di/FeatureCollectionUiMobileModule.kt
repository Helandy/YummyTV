package su.afk.yummy.tv.feature.collection.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.collection.IMobileCollectionEntry
import su.afk.yummy.tv.feature.collection.ui.mobile.navigator.CollectionNavRegistrar

val featureCollectionUiMobileModule = module {
    factory { CollectionNavRegistrar() }
    factory<IMobileCollectionEntry> { get<CollectionNavRegistrar>() }
}
