package su.afk.yummy.tv.feature.collection.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.collection.CollectionAnalytics
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.collection.deeplink.CollectionDeepLinkResolver
import su.afk.yummy.tv.feature.collection.navigator.CollectionNavigator
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_create_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_create_error
import su.afk.yummy.tv.feature.collection.resources.collection_delete_error
import su.afk.yummy.tv.feature.collection.resources.collection_load_error
import su.afk.yummy.tv.feature.collection.resources.collection_update_error
import su.afk.yummy.tv.feature.collection.resources.collection_vote_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_vote_error
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator

val featureCollectionPresentationModule = module {
    factory { CollectionAnalytics(tracker = get()) }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val commentsNavigator = get<ICommentsNavigator>()
        val accountNavigator = get<IAccountNavigator>()
        val appearanceSettingsStore = get<AppearanceSettingsStore>()
        CollectionViewModel.Factory { collectionId ->
            CollectionViewModel(
                collectionId = collectionId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                openComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.COLLECTION, collectionId, it)) },
                openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                getCollection = get(),
                getAccountSession = get(),
                voteCollection = get(),
                removeCollectionVote = get(),
                updateCollection = get(),
                deleteCollection = get(),
                deleteError = { UiText.ComposeRes(Res.string.collection_delete_error) },
                loadError = UiText.ComposeRes(Res.string.collection_load_error),
                updateError = { UiText.ComposeRes(Res.string.collection_update_error) },
                voteAuthRequired = { UiText.ComposeRes(Res.string.collection_vote_auth_required) },
                voteError = { UiText.ComposeRes(Res.string.collection_vote_error) },
                layouts = appearanceSettingsStore.titleCardLayout,
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val collectionNavigator = get<ICollectionNavigator>()
        CollectionsCatalogViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
            getCollections = get(),
            mutationNotifier = get(),
            createCollection = get(),
            getAccountSession = get(),
            createAuthRequired = { UiText.ComposeRes(Res.string.collection_create_auth_required) },
            createError = { UiText.ComposeRes(Res.string.collection_create_error) },
        )
    }
    factory { CollectionDeepLinkResolver(collectionNavigator = get()) }
    factory { CollectionNavigator() }
    single<ICollectionNavigator> { get<CollectionNavigator>() }
    factory<DeepLinkResolver>(named("FeatureCollectionPresentation.bindCollectionDeepLinkResolver")) { get<CollectionDeepLinkResolver>() }
}
