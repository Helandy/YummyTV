package su.afk.yummy.tv.feature.reviews.details

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.mutation.PendingMutation
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.domain.reviews.usecase.DeleteReviewUseCase
import su.afk.yummy.tv.domain.reviews.usecase.GetReviewDetailsUseCase
import su.afk.yummy.tv.domain.reviews.usecase.VoteReviewUseCase

class ReviewDetailsViewModel(
    private val reviewId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openAuthor: (Int) -> Unit,
    private val openComments: (Int?) -> Unit,
    private val openAnime: (Int) -> Unit,
    private val getReviewDetails: GetReviewDetailsUseCase,
    private val voteReview: VoteReviewUseCase,
    private val deleteReview: DeleteReviewUseCase,
    private val authRequired: () -> String,
    private val voteError: () -> String,
    private val deleteError: () -> String,
    private val pendingMutationQueue: PendingMutationQueue,
    private val userIds: Flow<Int>,
) : BaseViewModel<ReviewDetailsState.State, ReviewDetailsState.Event, ReviewDetailsState.Effect>() {
    fun interface Factory {
        fun create(reviewId: Int): ReviewDetailsViewModel
    }

    override fun createInitialState() = ReviewDetailsState.State()

    init {
        userIds.onEach { setState { copy(currentUserId = it) } }
            .launchIn(viewModelScope); load()
    }

    override fun onEvent(event: ReviewDetailsState.Event) {
        when (event) {
            ReviewDetailsState.Event.BackSelected -> back()
            ReviewDetailsState.Event.RetrySelected -> load()
            ReviewDetailsState.Event.DeleteConfirmed -> delete()
            is ReviewDetailsState.Event.VoteSelected -> vote(event.vote)
            is ReviewDetailsState.Event.AuthorSelected -> openAuthor(event.userId)

            is ReviewDetailsState.Event.AnimeSelected -> openAnime(event.animeId)

            ReviewDetailsState.Event.CommentsSelected -> openComments(currentState.details?.commentsCount)
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState {
                copy(
                    loading = true,
                    error = null
                )
            }; runSuspendCatching { getReviewDetails(reviewId) }.fold({
            setState {
                copy(
                    loading = false,
                    details = it
                )
            }
        }, { setState { copy(loading = false, error = UiText.Failure(it)) } })
        }
    }

    private fun vote(vote: ReviewVote) {
        if (currentState.currentUserId <= 0) {
            toast(authRequired()); return
        }
        val old = currentState.details ?: return
        val optimistic =
            old.copy(review = old.review.copy(reactions = old.review.reactions.optimistic(vote)))
        setState { copy(details = optimistic) }
        viewModelScope.launch {
            runSuspendCatching { voteReview(reviewId, vote) }.fold(
                { saved ->
                    setState {
                        copy(details = details?.let {
                            it.copy(
                                review = it.review.copy(
                                    reactions = saved
                                )
                            )
                        })
                    }
                },
                { error ->
                    // Офлайн: оптимистичная реакция остаётся, мутация уйдёт из очереди сама.
                    val mutation = PendingMutation.VoteReview(reviewId, vote.apiValue)
                    if (!pendingMutationQueue.enqueueOnNetworkFailure(mutation, error)) {
                        setState { copy(details = old) }
                        toast(voteError())
                    }
                },
            )
        }
    }

    private fun delete() {
        if (!currentState.isOwner) return; viewModelScope.launch {
            setState { copy(deleting = true) }; runSuspendCatching {
            deleteReview(
                reviewId
            )
        }.fold({
            if (it) {
                setEffect(ReviewDetailsState.Effect.Deleted); back()
            } else toast(deleteError())
        }, { toast(deleteError()) }); setState {
            copy(
                deleting = false
            )
        }
        }
    }

    private fun toast(message: String) = setEffect(ReviewDetailsState.Effect.ShowToast(message))
}
