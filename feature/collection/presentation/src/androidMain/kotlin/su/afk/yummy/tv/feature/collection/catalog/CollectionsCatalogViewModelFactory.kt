package su.afk.yummy.tv.feature.collection.catalog

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.domain.collection.usecase.CreateCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.GetCollectionsUseCase
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_create_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_create_error
internal fun createAndroidCollectionsCatalogViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    collectionNavigator: ICollectionNavigator,
    getCollections: GetCollectionsUseCase,
    mutationNotifier: CollectionMutationRepository,
    createCollection: CreateCollectionUseCase,
    getAccountSession: GetAccountSessionUseCase,
    stringProvider: StringProvider,
): CollectionsCatalogViewModel = CollectionsCatalogViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = nav::back,
    openCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
    getCollections = getCollections,
    mutationNotifier = mutationNotifier,
    createCollection = createCollection,
    getAccountSession = getAccountSession,
    createAuthRequired = { runBlocking { getString(Res.string.collection_create_auth_required) } },
    createError = { runBlocking { getString(Res.string.collection_create_error) } },
)
