package su.afk.yummy.tv.feature.bloggers.details

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerDetailsUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.SetBloggerSubscribedUseCase
import su.afk.yummy.tv.feature.bloggers.BLOGGER_VIDEOS_PAGE_SIZE

class BloggerDetailsViewModel(
    private val bloggerId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openVideo: (Int) -> Unit,
    private val getDetails: GetBloggerDetailsUseCase,
    private val getVideos: GetBloggerVideosUseCase,
    private val setSubscribed: SetBloggerSubscribedUseCase,
    private val authRequired: suspend () -> String,
    userIds: Flow<Int>,
) : BaseViewModel<BloggerDetailsState.State, BloggerDetailsState.Event, BloggerDetailsState.Effect>() {
    override fun createInitialState() = BloggerDetailsState.State()

    init {
        userIds.onEach { setState { copy(currentUserId = it) } }
            .launchIn(viewModelScope)
        load()
    }

    override fun onEvent(event: BloggerDetailsState.Event) {
        when (event) {
            BloggerDetailsState.Event.BackSelected -> back()
            BloggerDetailsState.Event.RetrySelected -> load()
            BloggerDetailsState.Event.SubscribeSelected -> toggleSubscription()
            is BloggerDetailsState.Event.VideoSelected -> openVideo(event.videoId)
        }
    }

    private fun load() = viewModelScope.launch {
        setState { copy(loading = true, error = null) }
        runSuspendCatching {
            coroutineScope {
                val details = async { getDetails(bloggerId) }
                val videos =
                    async { getVideos(bloggerId = bloggerId, limit = BLOGGER_VIDEOS_PAGE_SIZE) }
                details.await() to videos.await()
            }
        }.fold(
            { (blogger, videos) ->
                setState {
                    copy(
                        blogger = blogger,
                        videos = videos.distinctBy { it.id }.toImmutableList(),
                        loading = false
                    )
                }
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

    private fun toggleSubscription() {
        if (currentState.currentUserId <= 0) {
            viewModelScope.launch { setEffect(BloggerDetailsState.Effect.ShowToast(authRequired())) }
            return
        }
        val old = currentState.blogger ?: return
        if (currentState.subscribing) return
        val target = !old.isSubscribed
        setState { copy(blogger = old.copy(isSubscribed = target), subscribing = true) }
        viewModelScope.launch {
            runSuspendCatching { setSubscribed(bloggerId, target) }.fold(
                { subscribers ->
                    setState {
                        copy(
                            blogger = blogger?.copy(
                                subscribers = subscribers,
                                isSubscribed = target
                            ), subscribing = false
                        )
                    }
                },
                { error ->
                    setState { copy(blogger = old, subscribing = false) }
                    setEffect(
                        BloggerDetailsState.Effect.ShowToast(
                            errorHandler.parse(error, navigate = false).message
                        )
                    )
                },
            )
        }
    }

    fun interface Factory {
        fun create(bloggerId: Int): BloggerDetailsViewModel
    }
}
