package su.afk.yummy.tv.feature.collection.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.collection.ITvCollectionEntry
import su.afk.yummy.tv.feature.collection.ui.tv.navigator.CollectionNavRegistrar

val featureCollectionUiTvModule = module {
    factory { CollectionNavRegistrar() }
    factory<ITvCollectionEntry> { get<CollectionNavRegistrar>() }
}
