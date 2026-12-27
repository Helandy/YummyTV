package su.afk.yummy.tv.feature.comments

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.utils.paging.pagingFlow
import su.afk.yummy.tv.domain.comments.model.Comment
import su.afk.yummy.tv.domain.comments.model.CommentDraft
import su.afk.yummy.tv.domain.comments.model.CommentReportReason
import su.afk.yummy.tv.domain.comments.model.CommentSort
import su.afk.yummy.tv.domain.comments.model.CommentTarget
import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.domain.comments.usecase.GetCommentChildrenUseCase
import su.afk.yummy.tv.domain.comments.usecase.GetCommentsUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.CommentsState.CommentUi
import su.afk.yummy.tv.feature.comments.CommentsState.ComposerMode
import su.afk.yummy.tv.feature.comments.handler.CommentsMutationHandler
import su.afk.yummy.tv.feature.comments.mapper.toCommentUi
import su.afk.yummy.tv.feature.comments.model.CommentMessage
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_auth_required
import su.afk.yummy.tv.feature.comments.resources.comments_delete_error
import su.afk.yummy.tv.feature.comments.resources.comments_empty_text
import su.afk.yummy.tv.feature.comments.resources.comments_load_error
import su.afk.yummy.tv.feature.comments.resources.comments_permission_denied
import su.afk.yummy.tv.feature.comments.resources.comments_report_error
import su.afk.yummy.tv.feature.comments.resources.comments_report_sent
import su.afk.yummy.tv.feature.comments.resources.comments_vote_error
import su.afk.yummy.tv.feature.comments.utils.findUi
import su.afk.yummy.tv.feature.comments.utils.replaceComment
import su.afk.yummy.tv.feature.comments.utils.updateVote
import su.afk.yummy.tv.feature.comments.utils.withOverlays
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator

private const val COMMENTS_PAGE_SIZE = 20

/** Цели, у которых есть собственный экран, куда можно перейти из комментариев. */
private fun CommentTargetType.hasDetails() = this == CommentTargetType.ANIME || this == CommentTargetType.POST

class CommentsViewModel internal constructor(
    private val targetType: CommentTargetType,
    private val targetId: Int,
    private val initialTotalCount: Int?,
    private val showDetailsAction: Boolean,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val accountNavigator: IAccountNavigator,
    private val detailsNavigator: IDetailsNavigator,
    private val postsNavigator: IPostsNavigator,
    private val settingsStore: YaniAccountSettingsStore,
    private val getComments: GetCommentsUseCase,
    private val getCommentChildren: GetCommentChildrenUseCase,
    private val mutationHandler: CommentsMutationHandler,
    private val analytics: CommentsAnalytics,
    private val replaceDialog: Boolean = false,
) : BaseViewModel<CommentsState.State, CommentsState.Event, CommentsState.Effect>() {

    fun interface Factory {
        fun create(
            targetType: CommentTargetType,
            targetId: Int,
            totalCount: Int?,
            showDetailsAction: Boolean,
        ): CommentsViewModel
    }

    private val target = CommentTarget(targetType, targetId)

    // В ленте комментариев пользователя важнее свежие, у тайтлов — лучшие.
    private val defaultSort = CommentSort.BEST

    /** Сортировки, чей кэшированный поток устарел (правки, обновление): пересоздаём при выборе вкладки. */
    private val staleSorts = mutableSetOf<CommentSort>()

    private fun createFlowsBySort() =
        CommentSort.entries.associateWith { createCommentsFlow(it) }.toPersistentMap()

    override fun createInitialState(): CommentsState.State {
        val flows = createFlowsBySort()
        return CommentsState.State(
            sort = defaultSort,
            comments = flows.getValue(defaultSort),
            commentsBySort = flows,
            totalCount = initialTotalCount,
            hasDetailsAction = showDetailsAction && targetType.hasDetails(),
        )
    }

    private var visibleComments: Map<Int, CommentUi> = emptyMap()

    init {
        analytics.eventScreenOpened(target, currentState.sort)
        settingsStore.yaniUserId
            .onEach { userId -> setState { copy(currentUserId = userId) } }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: CommentsState.Event) {
        when (event) {
            CommentsState.Event.BackSelected -> nav.back()
            CommentsState.Event.RetrySelected -> {
                analytics.eventRetrySelected(target, currentState.sort)
                reloadComments()
            }

            CommentsState.Event.RefreshSelected -> {
                analytics.eventRefreshSelected(target, currentState.sort)
                reloadComments(forceRefresh = true)
            }

            is CommentsState.Event.SortSelected -> {
                if (event.sort != currentState.sort) {
                    analytics.eventSortSelected(target, event.sort)
                    val current = currentState
                    // Локальные правки живут только на активной вкладке: после их сброса кэш всех
                    // вкладок расходится с сервером, поэтому они перезагрузятся при выборе.
                    if (current.prependedComments.isNotEmpty() || current.commentOverlays.isNotEmpty() ||
                        current.deletedCommentIds.isNotEmpty()
                    ) {
                        staleSorts.addAll(CommentSort.entries)
                    }
                    val selectedFlow = if (staleSorts.remove(event.sort)) {
                        createCommentsFlow(event.sort)
                    } else {
                        current.commentsBySort[event.sort] ?: createCommentsFlow(event.sort)
                    }
                    setState {
                        copy(
                            sort = event.sort,
                            comments = selectedFlow,
                            commentsBySort = commentsBySort.put(event.sort, selectedFlow),
                            prependedComments = persistentListOf(),
                            commentOverlays = persistentMapOf(),
                            deletedCommentIds = persistentSetOf(),
                            error = null,
                        )
                    }
                }
            }

            is CommentsState.Event.VisibleCommentsChanged -> {
                visibleComments = event.comments.associateBy { it.comment.id }
            }

            is CommentsState.Event.ComposerTextChanged -> setState { copy(composerText = event.text) }
            CommentsState.Event.SubmitSelected -> submit()
            CommentsState.Event.ComposerCancelled -> resetComposer()
            is CommentsState.Event.ReplySelected -> startReply(event.commentId)
            is CommentsState.Event.EditSelected -> startEdit(event.commentId)
            is CommentsState.Event.DeleteSelected ->
                findComment(event.commentId)?.let {
                    analytics.eventDeleteSelected(target, event.commentId)
                    setState { copy(pendingDelete = it) }
                }

            CommentsState.Event.DeleteConfirmed -> confirmDelete()
            CommentsState.Event.DeleteDismissed -> setState { copy(pendingDelete = null) }
            is CommentsState.Event.ReportSelected -> {
                if (!canMutate()) return
                findComment(event.commentId)?.let {
                    analytics.eventReportSelected(target, event.commentId)
                    setState { copy(pendingReport = it) }
                }
            }

            is CommentsState.Event.ReportConfirmed -> confirmReport(event.reason)
            CommentsState.Event.ReportDismissed -> setState { copy(pendingReport = null) }
            is CommentsState.Event.VoteSelected -> vote(event.commentId, event.vote)
            is CommentsState.Event.ChildrenToggleSelected -> toggleChildren(event.commentId)
            is CommentsState.Event.LoadMoreChildrenSelected -> loadChildren(
                event.commentId,
                append = true,
            )

            is CommentsState.Event.AuthorSelected -> {
                if (event.userId > 0) {
                    analytics.eventAuthorSelected(target, event.userId)
                    val profile = accountNavigator.getUserProfileDest(event.userId)
                    if (replaceDialog) nav.replace(profile) else nav.navigate(profile)
                }
            }

            CommentsState.Event.DetailsSelected -> when (targetType) {
                CommentTargetType.ANIME -> nav.navigate(detailsNavigator.getDetailsDest(targetId))
                CommentTargetType.POST -> nav.navigate(postsNavigator.details(targetId))
                else -> Unit
            }

            is CommentsState.Event.AnimeSelected -> {
                if (event.animeId > 0) nav.navigate(detailsNavigator.getDetailsDest(event.animeId))
            }
        }
    }

    override fun onRetry() {
        analytics.eventRetrySelected(target, currentState.sort)
        reloadComments()
    }

    private fun reloadComments(forceRefresh: Boolean = false) {
        visibleComments = emptyMap()
        // Пересоздаём только активную вкладку (соседние не перезапрашиваются разом), остальные
        // помечаем устаревшими до выбора.
        val activeSort = currentState.sort
        val activeFlow = createCommentsFlow(activeSort, forceRefreshFirstPage = forceRefresh)
        staleSorts.addAll(CommentSort.entries - activeSort)
        setState {
            copy(
                comments = activeFlow,
                commentsBySort = commentsBySort.put(sort, activeFlow),
                prependedComments = persistentListOf(),
                commentOverlays = persistentMapOf(),
                deletedCommentIds = persistentSetOf(),
                error = null,
                isModerator = false,
            )
        }
    }

    private fun createCommentsFlow(
        sort: CommentSort,
        forceRefreshFirstPage: Boolean = false,
    ) = pagingFlow(
        viewModelScope,
        pageSize = COMMENTS_PAGE_SIZE,
        itemKey = { it.comment.id },
    ) { limit, offset ->
        loadCommentsPage(
            sort = sort,
            limit = limit,
            skip = offset,
            forceRefresh = forceRefreshFirstPage && offset == 0,
        )
    }

    private suspend fun loadCommentsPage(
        sort: CommentSort,
        limit: Int,
        skip: Int,
        forceRefresh: Boolean,
    ): List<CommentUi> =
        runSuspendCatching {
            getComments(
                targetType = targetType,
                targetId = targetId,
                limit = limit,
                skip = skip,
                sort = sort,
                forceRefresh = forceRefresh,
            )
        }.fold(
            onSuccess = { page ->
                // isModerator — свойство цели, а не сортировки: учитываем и предзагрузку соседней вкладки.
                setState {
                    copy(
                        isModerator = isModerator || page.isModerator,
                        error = if (sort == currentState.sort) null else error,
                    )
                }
                page.comments.map { it.toCommentUi() }
            },
            onFailure = { error ->
                analytics.eventLoadError(target, sort, error)
                // Ошибка соседней (предзагружаемой) вкладки не должна задевать активную.
                if (sort == currentState.sort) {
                    setState {
                        copy(
                            error = UiText.Failure(error, UiText.ComposeRes(Res.string.comments_load_error)),
                        )
                    }
                }
                throw error
            },
        )

    private fun submit() {
        if (!canMutate()) return
        val text = currentState.composerText.trim()
        if (text.isBlank()) {
            showToast(CommentMessage.EMPTY_TEXT)
            return
        }
        viewModelScope.launch {
            setState { copy(isMutating = true) }
            when (val mode = currentState.composerMode) {
                ComposerMode.New -> mutationHandler.create(
                    targetType,
                    targetId,
                    CommentDraft(text),
                ).onSuccess { created ->
                    analytics.eventCreated(target, created.id)
                    setState {
                        copy(
                            isMutating = false,
                            composerText = "",
                            composerMode = ComposerMode.New,
                            totalCount = totalCount?.plus(1),
                            prependedComments = if (sort == CommentSort.OLD) {
                                prependedComments
                            } else {
                                (listOf(created.toCommentUi()) + prependedComments).toImmutableList()
                            },
                        )
                    }
                    if (currentState.sort == CommentSort.OLD) reloadComments(forceRefresh = true)
                }.onFailure { showMutationError(it) }

                is ComposerMode.Reply -> mutationHandler.create(
                    targetType,
                    targetId,
                    CommentDraft(
                        text = text,
                        parentCommentId = mode.parentCommentId,
                        replyToCommentId = mode.replyToCommentId,
                    ),
                ).onSuccess { created ->
                    analytics.eventReplyCreated(target, created.id)
                    setState { copy(totalCount = totalCount?.plus(1)) }
                    resetComposer(isMutating = false)
                    loadChildren(mode.parentCommentId, append = false, forceVisible = true)
                }.onFailure { showMutationError(it) }

                is ComposerMode.Edit -> mutationHandler.update(
                    mode.commentId,
                    text,
                ).onSuccess { updated ->
                    analytics.eventUpdated(target, updated.id)
                    setState {
                        copy(
                            isMutating = false,
                            composerText = "",
                            composerMode = ComposerMode.New,
                            commentOverlays = commentOverlays + (
                                updated.id to (
                                    visibleCommentTree()
                                        .replaceComment(updated)
                                        .findUi(updated.id)
                                        ?: updated.toCommentUi()
                                    )
                                ),
                        )
                    }
                }.onFailure { showMutationError(it) }
            }
        }
    }

    private fun startReply(commentId: Int) {
        if (!canMutate()) return
        val comment = findComment(commentId) ?: return
        val parentId = comment.parentId ?: comment.id
        analytics.eventReplySelected(target, commentId)
        setState {
            copy(
                composerMode = ComposerMode.Reply(
                    parentCommentId = parentId,
                    replyToCommentId = comment.id,
                    replyToName = comment.author.name,
                    replyToAvatarUrl = comment.author.avatarSmallUrl,
                ),
                composerText = "",
            )
        }
    }

    private fun startEdit(commentId: Int) {
        val comment = findComment(commentId) ?: return
        if (!canEditOrDelete(comment)) return
        analytics.eventEditSelected(target, commentId)
        setState {
            copy(
                composerMode = ComposerMode.Edit(comment.id),
                composerText = comment.text,
            )
        }
    }

    private fun confirmDelete() {
        val comment = currentState.pendingDelete ?: return
        if (!canEditOrDelete(comment)) return
        viewModelScope.launch {
            setState { copy(isMutating = true) }
            mutationHandler.delete(comment.id).fold(
                onSuccess = { deleted ->
                    if (deleted) {
                        analytics.eventDeleted(target, comment.id)
                        setState {
                            copy(
                                isMutating = false,
                                pendingDelete = null,
                                deletedCommentIds = deletedCommentIds + comment.id,
                                totalCount = totalCount?.minus(1)?.coerceAtLeast(0),
                                prependedComments = prependedComments.filterNot {
                                    it.comment.id == comment.id
                                }.toImmutableList(),
                            )
                        }
                    } else {
                        showMutationError(CommentMessage.DELETE_ERROR, keepDialog = true)
                    }
                },
                onFailure = {
                    showMutationError(
                        CommentMessage.DELETE_ERROR,
                        keepDialog = true,
                    )
                },
            )
        }
    }

    private fun confirmReport(reason: CommentReportReason) {
        val comment = currentState.pendingReport ?: return
        if (!canMutate()) return
        viewModelScope.launch {
            setState { copy(isMutating = true) }
            mutationHandler.report(comment.id, reason).fold(
                onSuccess = { reported ->
                    if (reported) {
                        analytics.eventReported(target, comment.id, reason)
                        setState { copy(isMutating = false, pendingReport = null) }
                        showToast(CommentMessage.REPORT_SENT)
                    } else {
                        showMutationError(CommentMessage.REPORT_ERROR, keepDialog = true)
                    }
                },
                onFailure = {
                    showMutationError(
                        CommentMessage.REPORT_ERROR,
                        keepDialog = true,
                    )
                },
            )
        }
    }

    private fun vote(commentId: Int, vote: CommentVote) {
        if (!canMutate()) return
        if (vote == CommentVote.NEUTRAL) return
        val comment = findComment(commentId) ?: return
        viewModelScope.launch {
            val result = mutationHandler.changeVote(commentId, comment.vote, vote)
            result.fold(
                onSuccess = { change ->
                    val voteResult = change.result
                    val newVote = change.vote
                    if (voteResult.success) {
                        analytics.eventVoteChanged(target, commentId, newVote)
                        setState {
                            val updated = visibleCommentTree()
                                .updateVote(commentId, voteResult, newVote)
                                .findUi(commentId)
                            if (updated == null) {
                                this
                            } else {
                                copy(commentOverlays = commentOverlays + (commentId to updated))
                            }
                        }
                    } else {
                        showMutationError(CommentMessage.VOTE_ERROR)
                    }
                },
                onFailure = { showMutationError(CommentMessage.VOTE_ERROR) },
            )
        }
    }

    private fun toggleChildren(commentId: Int) {
        val item = findCommentUi(commentId) ?: return
        if (item.childrenVisible) {
            analytics.eventRepliesHidden(target, commentId)
            updateCommentOverlay(commentId) { copy(childrenVisible = false) }
            return
        }
        if (item.children.isNotEmpty()) {
            analytics.eventRepliesShown(target, commentId)
            updateCommentOverlay(commentId) { copy(childrenVisible = true) }
            return
        }
        analytics.eventRepliesShown(target, commentId)
        loadChildren(commentId, append = false, forceVisible = true)
    }

    private fun loadChildren(
        commentId: Int,
        append: Boolean,
        forceVisible: Boolean = false,
    ) {
        val item = findCommentUi(commentId) ?: return
        if (item.childrenLoading) return
        viewModelScope.launch {
            val skip = if (append) item.children.size else 0
            if (append) {
                analytics.eventRepliesLoadMoreSelected(target, commentId)
            }
            setState {
                val updated = item.copy(
                    childrenLoading = true,
                    childrenError = null,
                    childrenVisible = forceVisible || item.childrenVisible,
                )
                copy(commentOverlays = commentOverlays + (commentId to updated))
            }
            runSuspendCatching { getCommentChildren(commentId, skip) }.fold(
                onSuccess = { page ->
                    setState {
                        val current = findCommentUi(commentId) ?: item
                        val updated = current.copy(
                            children = if (append) {
                                (current.children + page.comments.map { it.toCommentUi() }).toImmutableList()
                            } else {
                                page.comments.map { it.toCommentUi() }.toImmutableList()
                            },
                            childrenVisible = true,
                            childrenLoading = false,
                            childrenError = null,
                            childrenHasMore = page.comments.size >= COMMENTS_PAGE_SIZE,
                        )
                        copy(
                            commentOverlays = commentOverlays + (commentId to updated),
                            isModerator = page.isModerator || isModerator,
                        )
                    }
                },
                onFailure = { error ->
                    analytics.eventRepliesLoadError(target, commentId, error)
                    setState {
                        val current = findCommentUi(commentId) ?: item
                        copy(
                            commentOverlays = commentOverlays + (
                                commentId to current.copy(
                                    childrenLoading = false,
                                    childrenError = UiText.Failure(
                                        error,
                                        UiText.ComposeRes(Res.string.comments_load_error),
                                    ),
                                )
                                ),
                        )
                    }
                },
            )
        }
    }

    private fun canMutate(): Boolean {
        if (currentState.isSignedIn) return true
        showToast(CommentMessage.AUTH_REQUIRED)
        return false
    }

    private fun canEditOrDelete(comment: Comment): Boolean {
        if (currentState.currentUserId == comment.author.id || currentState.isModerator) return true
        showToast(CommentMessage.PERMISSION_DENIED)
        return false
    }

    private fun resetComposer(isMutating: Boolean = currentState.isMutating) {
        setState {
            copy(
                composerText = "",
                composerMode = ComposerMode.New,
                isMutating = isMutating,
            )
        }
    }

    private fun findComment(commentId: Int): Comment? =
        findCommentUi(commentId)?.comment

    private fun findCommentUi(commentId: Int): CommentUi? =
        visibleCommentTree().findUi(commentId)

    private fun visibleCommentTree(): List<CommentUi> =
        (currentState.prependedComments + visibleComments.values)
            .withOverlays(currentState.commentOverlays, currentState.deletedCommentIds)

    private fun updateCommentOverlay(
        commentId: Int,
        update: CommentUi.() -> CommentUi,
    ) {
        val item = findCommentUi(commentId) ?: return
        val updated = item.update()
        setState { copy(commentOverlays = commentOverlays + (commentId to updated)) }
    }

    private fun showMutationError(error: Throwable, keepDialog: Boolean = false) {
        val message = errorHandler.parse(error).message
        setEffect(CommentsState.Effect.ShowToast(UiText.Plain(message)))
        setState {
            copy(
                isMutating = false,
                pendingDelete = if (keepDialog) pendingDelete else null,
                pendingReport = if (keepDialog) pendingReport else null,
            )
        }
    }

    private fun showMutationError(key: CommentMessage, keepDialog: Boolean = false) {
        setEffect(CommentsState.Effect.ShowToast(messageText(key)))
        setState {
            copy(
                isMutating = false,
                pendingDelete = if (keepDialog) pendingDelete else null,
                pendingReport = if (keepDialog) pendingReport else null,
            )
        }
    }

    private fun showToast(key: CommentMessage) {
        setEffect(CommentsState.Effect.ShowToast(messageText(key)))
    }

    private fun messageText(key: CommentMessage): UiText = UiText.ComposeRes(
        when (key) {
            CommentMessage.AUTH_REQUIRED -> Res.string.comments_auth_required
            CommentMessage.DELETE_ERROR -> Res.string.comments_delete_error
            CommentMessage.EMPTY_TEXT -> Res.string.comments_empty_text
            CommentMessage.PERMISSION_DENIED -> Res.string.comments_permission_denied
            CommentMessage.REPORT_ERROR -> Res.string.comments_report_error
            CommentMessage.REPORT_SENT -> Res.string.comments_report_sent
            CommentMessage.VOTE_ERROR -> Res.string.comments_vote_error
        },
    )
}
