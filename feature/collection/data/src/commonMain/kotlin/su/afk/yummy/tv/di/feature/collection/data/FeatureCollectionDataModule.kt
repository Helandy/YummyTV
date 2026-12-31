package su.afk.yummy.tv.di.feature.collection.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.collection.di.CollectionDataModule
import su.afk.yummy.tv.data.collection.network.YaniCollectionApi
import su.afk.yummy.tv.data.collection.repository.DefaultCollectionMutationRepository
import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.domain.collection.repository.CollectionRepository

val featureCollectionDataModule = module {
    single { DefaultCollectionMutationRepository() }
    single<YaniCollectionApi> { CollectionDataModule.provideYaniCollectionApi(clientProvider = get()) }
    single<CollectionRepository> {
        CollectionDataModule.provideCollectionRepository(
            api = get(),
            collectionStorage = get(),
            accountStorage = get(),
            settingsStore = get(),
        )
    }
    single<CollectionMutationRepository> { CollectionDataModule.provideCollectionMutationRepository(impl = get()) }
}
