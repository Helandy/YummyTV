package su.afk.yummy.tv.data.collection.di

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.collection.CollectionStorage
import su.afk.yummy.tv.data.collection.network.YaniCollectionApi
import su.afk.yummy.tv.data.collection.repository.DefaultCollectionMutationRepository
import su.afk.yummy.tv.data.collection.repository.YaniCollectionDetailRepository
import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.domain.collection.repository.CollectionRepository

object CollectionDataModule {

    fun provideYaniCollectionApi(clientProvider: YaniClientProvider): YaniCollectionApi =
        YaniCollectionApi(clientProvider::get, YANI_BASE_URL)

    fun provideCollectionRepository(
        api: YaniCollectionApi,
        collectionStorage: CollectionStorage,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): CollectionRepository =
        YaniCollectionDetailRepository(
            api, collectionStorage, accountStorage::invalidateCollections,
            settingsStore::currentLanguageCode, Dispatchers.IO,
        )

    fun provideCollectionMutationRepository(
        impl: DefaultCollectionMutationRepository,
    ): CollectionMutationRepository = impl
}
