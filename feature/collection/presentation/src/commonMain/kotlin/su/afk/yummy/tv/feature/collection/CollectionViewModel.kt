package su.afk.yummy.tv.feature.collection

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.collection.model.CollectionVote
import su.afk.yummy.tv.domain.collection.model.UpdateCollectionRequest
import su.afk.yummy.tv.domain.collection.usecase.DeleteCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.GetCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.RemoveCollectionVoteUseCase
import su.afk.yummy.tv.domain.collection.usecase.UpdateCollectionUseCase
import su.afk.yummy.tv.domain.collection.usecase.VoteCollectionUseCase

class CollectionViewModel internal constructor(
    private val collectionId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openAnime: (Int) -> Unit,
    private val openComments: (Int?) -> Unit,
    private val openAuthor: (Int) -> Unit,
    private val getCollection: GetCollectionUseCase,
    private val getAccountSession: GetAccountSessionUseCase,
    private val voteCollection: VoteCollectionUseCase,
    private val removeCollectionVote: RemoveCollectionVoteUseCase,
    private val updateCollection: UpdateCollectionUseCase,
    private val deleteCollection: DeleteCollectionUseCase,
    private val deleteError: () -> UiText,
    private val loadError: UiText,
    private val updateError: () -> UiText,
    private val voteAuthRequired: () -> UiText,
    private val voteError: () -> UiText,
    private val layouts: Flow<TitleCardLayout>,
    private val analytics: CollectionAnalytics,
) : BaseViewModel<CollectionState.State, CollectionState.Event, CollectionState.Effect>() {

    fun interface Factory {
        fun create(collectionId: Int): CollectionViewModel
    }

    override fun createInitialState() = CollectionState.State()

    init {
        analytics.eventScreenOpened(collectionId)
        layouts
            .onEach { layout -> setState { copy(titleCardLayout = layout) } }
            .launchIn(viewModelScope)
        load()
    }

    override fun onEvent(event: CollectionState.Event) {
        when (event) {
            CollectionState.Event.BackSelected -> back()
            CollectionState.Event.RetrySelected -> {
                analytics.eventRetry(collectionId)
                load()
            }

            is CollectionState.Event.AnimeSelected -> {
                val animeName = currentState.collection?.animes?.firstOrNull { it.id == event.animeId }?.title
                analytics.eventAnimeSelected(collectionId, event.animeId, animeName)
                openAnime(event.animeId)
            }

            is CollectionState.Event.VoteSelected -> vote(event.vote)
            CollectionState.Event.EditSelected -> openEditDialog()
            CollectionState.Event.EditDismissed -> dismissEditDialog()
            CollectionState.Event.EditConfirmed -> update()
            is CollectionState.Event.EditTitleChanged -> setState { copy(editTitle = event.title) }
            is CollectionState.Event.EditDescriptionChanged ->
                setState { copy(editDescription = event.description) }

            is CollectionState.Event.EditPublicChanged ->
                setState { copy(editIsPublic = event.isPublic) }

            CollectionState.Event.DeleteSelected -> openDeleteDialog()
            CollectionState.Event.DeleteDismissed -> dismissDeleteDialog()
            CollectionState.Event.DeleteConfirmed -> delete()
            CollectionState.Event.CommentsSelected -> openComments(currentState.collection?.commentsCount)

            CollectionState.Event.AuthorSelected -> currentState.collection
                ?.ownerId
                ?.takeIf { it > 0 }
                ?.let { openAuthor(it) }

            is CollectionState.Event.GridScrolled -> setState {
                copy(
                    firstVisibleItemIndex = event.index,
                    firstVisibleItemScrollOffset = event.offset
                )
            }
        }
    }

    private fun openEditDialog() {
        val collection = currentState.collection ?: return
        if (!currentState.isOwner || currentState.isUpdating || currentState.isDeleting) return
        setState {
            copy(
                isEditDialogVisible = true,
                editTitle = collection.title,
                editDescription = collection.description,
                editIsPublic = collection.isPublic,
            )
        }
    }

    private fun dismissEditDialog() {
        if (!currentState.isUpdating) setState { copy(isEditDialogVisible = false) }
    }

    private fun update() {
        if (!currentState.isOwner || currentState.isUpdating || currentState.isDeleting) return
        val title = currentState.editTitle.trim()
        if (title.isEmpty()) return
        val request = UpdateCollectionRequest(
            title = title,
            description = currentState.editDescription.trim(),
            isPublic = currentState.editIsPublic,
        )
        viewModelScope.launch {
            setState { copy(isUpdating = true) }
            runSuspendCatching { updateCollection(collectionId, request) }.fold(
                onSuccess = { updated ->
                    if (updated) {
                        setState {
                            copy(
                                isUpdating = false,
                                isEditDialogVisible = false,
                                collection = collection?.copy(
                                    title = request.title,
                                    description = request.description,
                                    isPublic = request.isPublic,
                                ),
                            )
                        }
                    } else {
                        showMutationError(updateError(), updating = true)
                    }
                },
                onFailure = {
                    showMutationError(
                        updateError(),
                        updating = true
                    )
                },
            )
        }
    }

    private fun openDeleteDialog() {
        if (!currentState.isOwner || currentState.isUpdating || currentState.isDeleting) return
        setState { copy(isDeleteDialogVisible = true) }
    }

    private fun dismissDeleteDialog() {
        if (!currentState.isDeleting) setState { copy(isDeleteDialogVisible = false) }
    }

    private fun delete() {
        if (!currentState.isOwner || currentState.isDeleting || currentState.isUpdating) return
        viewModelScope.launch {
            setState { copy(isDeleting = true) }
            runSuspendCatching { deleteCollection(collectionId) }.fold(
                onSuccess = { deleted ->
                    if (deleted) {
                        back()
                    } else {
                        showMutationError(deleteError(), updating = false)
                    }
                },
                onFailure = {
                    showMutationError(
                        deleteError(),
                        updating = false
                    )
                },
            )
        }
    }

    private fun showMutationError(message: UiText, updating: Boolean) {
        setState {
            if (updating) copy(isUpdating = false) else copy(isDeleting = false)
        }
        setEffect(CollectionState.Effect.ShowToast(message))
    }

    private fun vote(vote: CollectionVote) {
        if (vote == CollectionVote.NEUTRAL) return
        val collection = currentState.collection ?: return
        if (currentState.isVoteLoading) return
        viewModelScope.launch {
            if (!canVoteCollection()) return@launch
            setState { copy(isVoteLoading = true) }
            val currentVote = currentState.collection?.vote ?: CollectionVote.NEUTRAL
            runSuspendCatching {
                if (currentVote == vote) {
                    removeCollectionVote(collectionId) to CollectionVote.NEUTRAL
                } else {
                    voteCollection(collectionId, vote) to vote
                }
            }.fold(
                onSuccess = { (result, newVote) ->
                    setState {
                        copy(
                            isVoteLoading = false,
                            collection = collection.copy(
                                likesCount = result.likes,
                                dislikesCount = result.dislikes,
                                vote = newVote,
                            ),
                        )
                    }
                },
                onFailure = {
                    setState { copy(isVoteLoading = false) }
                    setEffect(
                        CollectionState.Effect.ShowToast(
                            voteError()
                        )
                    )
                },
            )
        }
    }

    private suspend fun canVoteCollection(): Boolean {
        val session = getAccountSession()
        if (session.isAuthorized && session.userId > 0) return true
        setEffect(
            CollectionState.Effect.ShowToast(
                voteAuthRequired()
            )
        )
        return false
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            runSuspendCatching {
                getAccountSession() to getCollection(collectionId)
            }.fold(
                onSuccess = { (session, collection) ->
                    setState {
                        copy(
                            isLoading = false,
                            currentUserId = session.userId.takeIf { session.isAuthorized } ?: 0,
                            collection = collection,
                        )
                    }
                },
                onFailure = { e ->
                    analytics.eventLoadError(e)
                    setState {
                        copy(
                            isLoading = false,
                            error = UiText.Failure(e, loadError)
                        )
                    }
                },
            )
        }
    }
}
