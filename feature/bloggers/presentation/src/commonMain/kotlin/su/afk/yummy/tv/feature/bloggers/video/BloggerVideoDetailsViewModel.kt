package su.afk.yummy.tv.feature.bloggers.video

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoReaction
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoVote
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerVideoDetailsUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.SetBloggerVideoVoteUseCase

class BloggerVideoDetailsViewModel(
    private val videoId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openBlogger: (Int) -> Unit,
    private val openComments: (Int?) -> Unit,
    private val getDetails: GetBloggerVideoDetailsUseCase,
    private val setVote: SetBloggerVideoVoteUseCase,
    private val authRequired: suspend () -> String,
    userIds: Flow<Int>,
) : BaseViewModel<BloggerVideoDetailsState.State, BloggerVideoDetailsState.Event, BloggerVideoDetailsState.Effect>() {
    override fun createInitialState() = BloggerVideoDetailsState.State()

    private var confirmedReaction: BloggerVideoReaction? = null
    private var queuedVote: BloggerVideoVote? = null
    private var voteJob: Job? = null

    init {
        userIds.onEach { setState { copy(currentUserId = it) } }
            .launchIn(viewModelScope)
        load()
    }

    override fun onEvent(event: BloggerVideoDetailsState.Event) {
        when (event) {
            BloggerVideoDetailsState.Event.BackSelected -> back()
            BloggerVideoDetailsState.Event.RetrySelected -> load()
            BloggerVideoDetailsState.Event.WatchSelected -> currentState.video?.let {
                setEffect(
                    BloggerVideoDetailsState.Effect.OpenVideo(it.watchUrl)
                )
            }

            BloggerVideoDetailsState.Event.BloggerSelected -> currentState.video?.let {
                openBlogger(it.creator.id)
            }

            is BloggerVideoDetailsState.Event.VoteSelected -> vote(event.vote)
            BloggerVideoDetailsState.Event.CommentsSelected -> openComments(currentState.video?.commentsCount)
        }
    }

    private fun load() = viewModelScope.launch {
        setState { copy(loading = true, error = null) }
        runSuspendCatching { getDetails(videoId) }.fold(
            { video ->
                confirmedReaction = video.reaction
                setState { copy(video = video, loading = false) }
            },
            { error ->
                setState {
                    copy(
                        loading = false,
                        error = UiText.Failure(error),
                    )
                }
            },
        )
    }

    private fun vote(selected: BloggerVideoVote) {
        if (currentState.currentUserId <= 0) {
            viewModelScope.launch { setEffect(BloggerVideoDetailsState.Effect.ShowToast(authRequired())) }
            return
        }
        val old = currentState.video ?: return
        val target = if (old.reaction.vote == selected) BloggerVideoVote.NONE else selected
        queuedVote = target
        setState {
            copy(
                video = old.copy(reaction = old.reaction.optimistic(target)),
                voting = true
            )
        }
        if (voteJob?.isActive == true) return
        voteJob = viewModelScope.launch { drainVoteQueue() }
    }

    private suspend fun drainVoteQueue() {
        while (true) {
            val target = queuedVote ?: break
            queuedVote = null
            runSuspendCatching { setVote(videoId, target) }.fold(
                { reaction ->
                    confirmedReaction = reaction
                    val nextTarget = queuedVote
                    setState {
                        copy(
                            video = video?.copy(
                                reaction = nextTarget?.let { reaction.optimistic(it) } ?: reaction
                            ),
                            voting = nextTarget != null,
                        )
                    }
                },
                { error ->
                    val nextTarget = queuedVote
                    val rollback = confirmedReaction
                    setState {
                        copy(
                            video = video?.let { currentVideo ->
                                rollback?.let { confirmed ->
                                    currentVideo.copy(
                                        reaction = nextTarget?.let { confirmed.optimistic(it) }
                                            ?: confirmed
                                    )
                                } ?: currentVideo
                            },
                            voting = nextTarget != null,
                        )
                    }
                    if (nextTarget == null) {
                        setEffect(
                            BloggerVideoDetailsState.Effect.ShowToast(
                                errorHandler.parse(error, navigate = false).message
                            )
                        )
                    }
                },
            )
        }
        voteJob = null
        setState { copy(voting = false) }
    }

    fun interface Factory {
        fun create(videoId: Int): BloggerVideoDetailsViewModel
    }
}
