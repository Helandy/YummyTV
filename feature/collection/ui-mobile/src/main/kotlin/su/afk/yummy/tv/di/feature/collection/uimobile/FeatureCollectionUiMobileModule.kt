package su.afk.yummy.tv.di.feature.collection.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.collection.IMobileCollectionEntry
import su.afk.yummy.tv.feature.collection.mobile.navigator.CollectionNavRegistrar

val featureCollectionUiMobileModule = module {
    factory { CollectionNavRegistrar() }
    factory<IMobileCollectionEntry> { get<CollectionNavRegistrar>() }
}
