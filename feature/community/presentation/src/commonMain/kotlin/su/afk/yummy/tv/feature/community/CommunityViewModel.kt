package su.afk.yummy.tv.feature.community

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import su.afk.yummy.community.presentation.loadCommunityFeed
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.domain.bloggers.usecase.CachedBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerVideosUseCase
import su.afk.yummy.tv.domain.posts.model.PostSort
import su.afk.yummy.tv.domain.posts.usecase.CachedPostsUseCase
import su.afk.yummy.tv.domain.posts.usecase.GetPostsUseCase
import su.afk.yummy.tv.feature.community.model.CommunitySection

/** Сколько элементов каждой ленты показываем на хабе; полный список открывается по «Все». */
private const val COMMUNITY_FEED_LIMIT = 10

class CommunityViewModel(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val openNews: () -> Unit,
    private val openVideos: () -> Unit,
    private val openPost: (Int) -> Unit,
    private val openVideo: (Int) -> Unit,
    private val openFriends: (Int) -> Unit,
    private val openAccount: () -> Unit,
    private val openDestination: (CommunitySection) -> Unit,
    private val newsError: UiText,
    private val videosError: UiText,
    private val observeAccountSession: ObserveAccountSessionUseCase,
    private val getPosts: GetPostsUseCase,
    private val cachedPosts: CachedPostsUseCase,
    private val cachedBloggerVideos: CachedBloggerVideosUseCase,
    private val getBloggerVideos: GetBloggerVideosUseCase,
) : BaseViewModel<CommunityState.State, CommunityState.Event, CommunityState.Effect>() {

    override fun createInitialState() = CommunityState.State()

    /** Id текущего пользователя; 0 — гость. Нужен только для перехода к списку друзей. */
    private var userId = 0

    init {
        observeAccountSession().onEach { userId = it.userId }.launchIn(viewModelScope)
        loadNews()
        loadVideos()
    }

    override fun onEvent(event: CommunityState.Event) {
        when (event) {
            is CommunityState.Event.SectionSelected -> openSection(event.section)
            CommunityState.Event.AllNewsSelected -> openNews()
            CommunityState.Event.AllVideosSelected -> openVideos()
            is CommunityState.Event.NewsSelected -> openPost(event.postId)
            is CommunityState.Event.VideoSelected -> openVideo(event.videoId)
            CommunityState.Event.NewsRetrySelected -> loadNews()
            CommunityState.Event.VideosRetrySelected -> loadVideos()
            CommunityState.Event.RefreshSelected -> refresh()
        }
    }

    private fun openSection(section: CommunitySection) {
        if (section == CommunitySection.FRIENDS) {
            // Гостю список друзей недоступен: ведём на вкладку профиля с формой входа.
            if (userId > 0) {
                openFriends(userId)
            } else {
                openAccount()
            }
            return
        }
        openDestination(section)
    }

    /** Обновляет обе ленты; уже показанные карточки остаются на месте, пока идёт запрос. */
    private fun refresh() {
        if (currentState.isRefreshing) return
        viewModelScope.launch {
            setState { copy(isRefreshing = true) }
            joinAll(loadNews(forceRefresh = true), loadVideos(forceRefresh = true))
            setState { copy(isRefreshing = false) }
        }
    }

    private fun loadNews(forceRefresh: Boolean = false): Job = viewModelScope.launch {
        setState { copy(isNewsLoading = news.isEmpty(), newsError = null) }
        loadCommunityFeed(
            cached = { if (currentState.news.isEmpty()) cachedPosts(null, PostSort.NEW.apiValue, COMMUNITY_FEED_LIMIT, 0) else null },
            fetch = { getPosts(null, PostSort.NEW.apiValue, COMMUNITY_FEED_LIMIT, 0, forceRefresh) },
            show = { rows ->
                setState { copy(news = rows.toImmutableList(), isNewsLoading = false) }
            },
            failed = { error ->
                setState {
                    copy(
                        isNewsLoading = false,
                        // Старую ленту при неудачном обновлении не прячем.
                        newsError = if (news.isEmpty()) {
                            UiText.Failure(error, newsError)
                        } else {
                            null
                        },
                    )
                }
            },
        )
    }

    private fun loadVideos(forceRefresh: Boolean = false): Job = viewModelScope.launch {
        setState { copy(isVideosLoading = videos.isEmpty(), videosError = null) }
        loadCommunityFeed(
            cached = { if (currentState.videos.isEmpty()) cachedBloggerVideos("all", null, BloggerVideoSort.NEW, COMMUNITY_FEED_LIMIT, 0) else null },
            fetch = { getBloggerVideos(limit = COMMUNITY_FEED_LIMIT, forceRefresh = forceRefresh) },
            show = { rows ->
                setState { copy(videos = rows.toImmutableList(), isVideosLoading = false) }
            },
            failed = { error ->
                setState {
                    copy(
                        isVideosLoading = false,
                        videosError = if (videos.isEmpty()) {
                            UiText.Failure(error, videosError)
                        } else {
                            null
                        },
                    )
                }
            },
        )
    }
}
