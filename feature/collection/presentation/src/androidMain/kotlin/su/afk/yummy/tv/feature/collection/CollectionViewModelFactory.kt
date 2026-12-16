package su.afk.yummy.tv.feature.collection

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.collection.usecase.DeleteCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.GetCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.RemoveCollectionVoteUseCase
import su.afk.yummy.tv.domain.collection.usecase.UpdateCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.VoteCollectionUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_delete_error
import su.afk.yummy.tv.feature.collection.resources.collection_load_error
import su.afk.yummy.tv.feature.collection.resources.collection_update_error
import su.afk.yummy.tv.feature.collection.resources.collection_vote_auth_required
import su.afk.yummy.tv.feature.collection.resources.collection_vote_error
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator

internal fun createAndroidCollectionViewModel(
    collectionId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    detailsNavigator: IDetailsNavigator,
    commentsNavigator: ICommentsNavigator,
    accountNavigator: IAccountNavigator,
    getCollection: GetCollectionUseCase,
    getAccountSession: GetAccountSessionUseCase,
    voteCollection: VoteCollectionUseCase,
    removeCollectionVote: RemoveCollectionVoteUseCase,
    updateCollection: UpdateCollectionUseCase,
    deleteCollection: DeleteCollectionUseCase,
    stringProvider: StringProvider,
    appearanceSettingsStore: AppearanceSettingsStore,
    analytics: CollectionAnalytics,
): CollectionViewModel = CollectionViewModel(
    collectionId = collectionId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = nav::back,
    openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    openComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.COLLECTION, collectionId, it)) },
    openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
    getCollection = getCollection,
    getAccountSession = getAccountSession,
    voteCollection = voteCollection,
    removeCollectionVote = removeCollectionVote,
    updateCollection = updateCollection,
    deleteCollection = deleteCollection,
    deleteError = { runBlocking { getString(Res.string.collection_delete_error) } },
    loadError = UiText.ComposeRes(Res.string.collection_load_error),
    updateError = { runBlocking { getString(Res.string.collection_update_error) } },
    voteAuthRequired = { runBlocking { getString(Res.string.collection_vote_auth_required) } },
    voteError = { runBlocking { getString(Res.string.collection_vote_error) } },
    layouts = appearanceSettingsStore.titleCardLayout,
    analytics = analytics,
)
