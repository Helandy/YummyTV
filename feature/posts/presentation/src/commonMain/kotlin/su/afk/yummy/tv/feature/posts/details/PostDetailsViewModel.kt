package su.afk.yummy.tv.feature.posts.details

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.posts.model.PostDetails
import su.afk.yummy.tv.domain.posts.model.PostVote
import su.afk.yummy.tv.domain.posts.usecase.GetPostDetailsUseCase
import su.afk.yummy.tv.domain.posts.usecase.RemovePostVoteUseCase
import su.afk.yummy.tv.domain.posts.usecase.VotePostUseCase

class PostDetailsViewModel(
    private val postId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val getPostDetails: GetPostDetailsUseCase,
    private val votePost: VotePostUseCase,
    private val removePostVote: RemovePostVoteUseCase,
    private val openAuthor: (Int) -> Unit,
    private val openAnime: (Int) -> Unit,
    private val openComments: (Int?) -> Unit,
    private val imagesFor: (PostDetails) -> List<String>,
    private val showImage: (String, List<String>, Int) -> Unit,
    private val authRequired: () -> UiText,
    private val voteError: () -> UiText,
    userIds: Flow<Int>,
) : BaseViewModel<PostDetailsState.State, PostDetailsState.Event, PostDetailsState.Effect>() {
    fun interface Factory {
        fun create(postId: Int): PostDetailsViewModel
    }

    override fun createInitialState() = PostDetailsState.State()

    init {
        userIds.onEach { setState { copy(currentUserId = it) } }
            .launchIn(viewModelScope)
        load()
    }

    /** Галерея из всех картинок поста в порядке показа, чтобы листать их, не выходя из просмотра. */
    private fun openImage(url: String) {
        val images = currentState.details?.let(imagesFor).orEmpty().ifEmpty { listOf(url) }
        showImage(url, images, images.indexOf(url).coerceAtLeast(0))
    }

    override fun onEvent(event: PostDetailsState.Event) {
        when (event) {
            PostDetailsState.Event.BackSelected -> back()
            PostDetailsState.Event.RetrySelected -> load()
            is PostDetailsState.Event.VoteSelected -> vote(event.vote)
            is PostDetailsState.Event.AnimeSelected -> openAnime(event.animeId)

            is PostDetailsState.Event.AuthorSelected -> openAuthor(event.userId)

            PostDetailsState.Event.CommentsSelected -> openComments(currentState.details?.comments)

            is PostDetailsState.Event.ImageSelected -> openImage(event.url)
        }
    }

    private fun load() = viewModelScope.launch {
        setState { copy(loading = true, error = null) }
        runSuspendCatching { getPostDetails(postId) }.fold(
            { setState { copy(loading = false, details = it) } },
            {
                setState {
                    copy(
                        loading = false,
                        error = UiText.Failure(it)
                    )
                }
            },
        )
    }

    private fun vote(target: PostVote) {
        if (currentState.currentUserId <= 0) {
            toast(authRequired()); return
        }
        if (currentState.voting) return
        val old = currentState.details ?: return
        val actualTarget = if (old.reaction.vote == target) PostVote.NONE else target
        setState {
            copy(
                details = old.copy(reaction = old.reaction.optimistic(actualTarget)),
                voting = true
            )
        }
        viewModelScope.launch {
            runSuspendCatching {
                if (actualTarget == PostVote.NONE) removePostVote(postId) else votePost(
                    postId,
                    actualTarget
                )
            }.fold(
                { saved ->
                    setState {
                        copy(
                            details = details?.copy(reaction = saved),
                            voting = false
                        )
                    }
                },
                {
                    setState { copy(details = old, voting = false) }
                    toast(voteError())
                },
            )
        }
    }

    private fun toast(message: UiText) = setEffect(PostDetailsState.Effect.ShowToast(message))
}
