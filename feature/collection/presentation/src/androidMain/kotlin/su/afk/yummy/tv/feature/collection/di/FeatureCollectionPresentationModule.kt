package su.afk.yummy.tv.feature.collection.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.feature.collection.CollectionAnalytics
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.collection.deeplink.CollectionDeepLinkResolver
import su.afk.yummy.tv.feature.collection.navigator.CollectionNavigator

val featureCollectionPresentationModule = module {
    factory { CollectionAnalytics(tracker = get()) }
    factory {
        CollectionViewModel.Factory { collectionId ->
            CollectionViewModel(
                collectionId = collectionId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                commentsNavigator = get(),
                accountNavigator = get(),
                getCollection = get(),
                getAccountSession = get(),
                voteCollection = get(),
                removeCollectionVote = get(),
                updateCollection = get(),
                deleteCollection = get(),
                appearanceSettingsStore = get(),
                analytics = get(),
            )
        }
    }
    factory {
        CollectionsCatalogViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            collectionNavigator = get(),
            getCollections = get(),
            mutationNotifier = get(),
            createCollection = get(),
            getAccountSession = get(),
        )
    }
    factory { CollectionDeepLinkResolver(collectionNavigator = get()) }
    factory { CollectionNavigator() }
    single<ICollectionNavigator> { get<CollectionNavigator>() }
    factory<DeepLinkResolver>(named("FeatureCollectionPresentation.bindCollectionDeepLinkResolver")) {
        get<CollectionDeepLinkResolver>()
    }
}
