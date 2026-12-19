package su.afk.yummy.tv.feature.collection.di

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.collection.CollectionAnalytics
import su.afk.yummy.tv.feature.collection.CollectionViewModel
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogViewModel
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_create_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_create_error
import su.afk.yummy.tv.feature.collection.resources.collection_delete_error
import su.afk.yummy.tv.feature.collection.resources.collection_load_error
import su.afk.yummy.tv.feature.collection.resources.collection_update_error
import su.afk.yummy.tv.feature.collection.resources.collection_vote_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_vote_error
import su.afk.yummy.tv.feature.details.IDetailsNavigator

val desktopCollectionPresentationModule = module {
    factory { CollectionAnalytics(get()) }
    factory {
        val nav = get<INavigationManager>()
        val details = get<IDetailsNavigator>()
        val comments = get<ICommentsNavigator>()
        val account = get<IAccountNavigator>()
        CollectionViewModel.Factory { collectionId ->
            CollectionViewModel(
                collectionId = collectionId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openAnime = { nav.navigate(details.getDetailsDest(it)) },
                openComments = { nav.navigate(comments.getCommentsDest(CommentTargetType.COLLECTION, collectionId, it)) },
                openAuthor = { nav.navigate(account.getUserProfileDest(it)) },
                getCollection = get(),
                getAccountSession = get(),
                voteCollection = get(),
                removeCollectionVote = get(),
                updateCollection = get(),
                deleteCollection = get(),
                deleteError = { runBlocking { getString(Res.string.collection_delete_error) } },
                loadError = su.afk.yummy.tv.core.model.text.UiText.ComposeRes(Res.string.collection_load_error),
                updateError = { runBlocking { getString(Res.string.collection_update_error) } },
                voteAuthRequired = { runBlocking { getString(Res.string.collection_vote_auth_required) } },
                voteError = { runBlocking { getString(Res.string.collection_vote_error) } },
                layouts = get<AppearanceSettingsStore>().titleCardLayout,
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val collections = get<su.afk.yummy.tv.feature.collection.ICollectionNavigator>()
        CollectionsCatalogViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openCollection = { nav.navigate(collections.getCollectionDest(it)) },
            getCollections = get(),
            mutationNotifier = get<CollectionMutationRepository>(),
            createCollection = get(),
            getAccountSession = get(),
            createAuthRequired = { runBlocking { getString(Res.string.collection_create_auth_required) } },
            createError = { runBlocking { getString(Res.string.collection_create_error) } },
        )
    }
}
