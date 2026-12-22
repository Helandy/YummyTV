package su.afk.yummy.tv.feature.bloggers.list

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.utils.paging.pagingFlow
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.domain.bloggers.usecase.GetAnimeBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggersDirectoryUseCase
import su.afk.yummy.tv.feature.bloggers.BLOGGER_VIDEOS_PAGE_SIZE

private const val ALL_CATEGORY_ID = "all"

class BloggerVideosListViewModel(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val getVideos: GetBloggerVideosUseCase,
    private val getAnimeVideos: GetAnimeBloggerVideosUseCase,
    private val getDirectory: GetBloggersDirectoryUseCase,
    private val openVideo: (Int) -> Unit,
    private val openBlogger: (Int) -> Unit,
    private val animeId: Int?,
) : BaseViewModel<BloggerVideosListState.State, BloggerVideosListState.Event, BloggerVideosListState.Effect>() {
    override fun createInitialState() = BloggerVideosListState.State(
        animeId = animeId,
        videos = createFlow(ALL_CATEGORY_ID, bloggerId = null, sort = BloggerVideoSort.NEW),
    )

    init {
        if (animeId == null) loadDirectory()
    }

    override fun onEvent(event: BloggerVideosListState.Event) {
        when (event) {
            BloggerVideosListState.Event.BackSelected -> back()
            is BloggerVideosListState.Event.VideoSelected -> openVideo(event.videoId)

            is BloggerVideosListState.Event.BloggerDetailsSelected -> openBlogger(event.bloggerId)

            is BloggerVideosListState.Event.CategorySelected -> {
                setState { copy(selectedCategory = event.id) }
                reloadVideos()
            }

            is BloggerVideosListState.Event.BloggerSelected -> {
                setState { copy(selectedBloggerId = event.id) }
                reloadVideos()
            }

            is BloggerVideosListState.Event.SortSelected -> {
                setState { copy(sort = event.sort) }
                reloadVideos()
            }

            BloggerVideosListState.Event.FiltersReset -> {
                setState { copy(selectedCategory = ALL_CATEGORY_ID, selectedBloggerId = null) }
                reloadVideos()
            }
        }
    }

    private fun loadDirectory() {
        viewModelScope.launch {
            runSuspendCatching { getDirectory() }.onSuccess { directory ->
                setState {
                    copy(
                        categories = directory.categories.toImmutableList(),
                        bloggers = directory.bloggers.toImmutableList(),
                    )
                }
            }
        }
    }

    private fun reloadVideos() {
        if (animeId != null) return
        setState { copy(videos = createFlow(selectedCategory, selectedBloggerId, sort)) }
    }

    private fun createFlow(category: String, bloggerId: Int?, sort: BloggerVideoSort) =
        pagingFlow(
            viewModelScope,
            pageSize = BLOGGER_VIDEOS_PAGE_SIZE,
            itemKey = { it.id },
        ) { limit, offset ->
            if (animeId != null) {
                getAnimeVideos(animeId, limit, offset)
            } else {
                getVideos(
                    category = category,
                    bloggerId = bloggerId,
                    sort = sort,
                    limit = limit,
                    offset = offset,
                )
            }
        }

    fun interface Factory {
        fun create(animeId: Int?): BloggerVideosListViewModel
    }
}
