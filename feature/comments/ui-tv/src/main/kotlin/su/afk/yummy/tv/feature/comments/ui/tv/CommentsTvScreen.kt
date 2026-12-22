package su.afk.yummy.tv.feature.comments.ui.tv

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.comments.CommentsState
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_empty
import su.afk.yummy.tv.feature.comments.resources.comments_title
import su.afk.yummy.tv.feature.comments.ui.tv.view.CommentsDialogs
import su.afk.yummy.tv.feature.comments.ui.tv.view.CommentsHeader
import su.afk.yummy.tv.feature.comments.ui.tv.view.CommentsList
import su.afk.yummy.tv.feature.comments.utils.buildVisibleComments
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
fun CommentsTvScreen(
    state: CommentsState.State,
    effect: Flow<CommentsState.Effect>,
    /** Встроен вкладкой в упрощённую ТВ-деталку: без своего «Назад», заголовка и автофокуса. */
    embedded: Boolean = false,
    onEvent: (CommentsState.Event) -> Unit,
) {
    val context = LocalContext.current
    val comments = state.comments.collectAsLazyPagingItems()
    val refreshState = comments.loadState.refresh
    val listState = rememberLazyListState()
    val headerFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    var dialogReturnFocusRequester by remember { mutableStateOf<FocusRequester?>(null) }

    val visibleComments = remember(
        state.prependedComments,
        state.commentOverlays,
        state.deletedCommentIds,
        comments.itemSnapshotList.items,
    ) {
        buildVisibleComments(state, comments.itemSnapshotList.items)
    }

    effect.collectAsEffect { event ->
        when (event) {
            is CommentsState.Effect.ShowToast ->
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(Unit) {
        if (!embedded) requestFocusUntilTimeout(headerFocusRequester)
    }
    LaunchedEffect(refreshState) {
        if (!embedded && refreshState is LoadState.Error && visibleComments.isEmpty()) {
            requestFocusUntilTimeout(retryFocusRequester)
        }
    }
    LaunchedEffect(state.sort) {
        listState.scrollToItem(0)
    }
    LaunchedEffect(visibleComments) {
        onEvent(CommentsState.Event.VisibleCommentsChanged(visibleComments))
    }
    LaunchedEffect(state.pendingDelete, state.pendingReport) {
        if (state.pendingDelete == null && state.pendingReport == null) {
            val requester = dialogReturnFocusRequester ?: return@LaunchedEffect
            dialogReturnFocusRequester = null
            val restored = requestFocusUntilTimeout(requester)
            if (!restored) requestFocusUntilTimeout(headerFocusRequester)
        }
    }

    BackHandler(enabled = !embedded && state.pendingDelete == null && state.pendingReport == null) {
        onEvent(CommentsState.Event.BackSelected)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = TvScreenPadding.Horizontal,
                vertical = TvScreenPadding.Vertical,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!embedded) {
                Text(
                    text = stringResource(Res.string.comments_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            CommentsHeader(
                selectedSort = state.sort,
                initialFocusRequester = headerFocusRequester,
                onSortSelected = { onEvent(CommentsState.Event.SortSelected(it)) },
                onRefresh = { onEvent(CommentsState.Event.RefreshSelected) },
                onOpenDetails = if (state.hasDetailsAction) {
                    { onEvent(CommentsState.Event.DetailsSelected) }
                } else {
                    null
                },
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                refreshState is LoadState.Loading && visibleComments.isEmpty() ->
                    TvLoadingScreen()

                refreshState is LoadState.Error && visibleComments.isEmpty() ->
                    TvStateMessage(
                        title = refreshState.error.uiMessage(),
                        icon = Icons.Filled.Warning,
                        retryLabel = androidStringResource(CoreR.string.common_retry),
                        retryFocusRequester = retryFocusRequester,
                        onRetry = {
                            onEvent(CommentsState.Event.RetrySelected)
                            comments.retry()
                        },
                    )

                visibleComments.isEmpty() -> TvStateMessage(
                    title = stringResource(Res.string.comments_empty),
                    icon = Icons.Filled.ChatBubbleOutline,
                )

                else -> CommentsList(
                    state = state,
                    comments = comments,
                    listState = listState,
                    fallbackFocusRequester = headerFocusRequester,
                    onDelete = { id, requester ->
                        dialogReturnFocusRequester = requester
                        onEvent(CommentsState.Event.DeleteSelected(id))
                    },
                    onReport = { id, requester ->
                        dialogReturnFocusRequester = requester
                        onEvent(CommentsState.Event.ReportSelected(id))
                    },
                    onVote = { id, vote ->
                        onEvent(CommentsState.Event.VoteSelected(id, vote))
                    },
                    onToggleChildren = {
                        onEvent(CommentsState.Event.ChildrenToggleSelected(it))
                    },
                    onLoadMoreChildren = {
                        onEvent(CommentsState.Event.LoadMoreChildrenSelected(it))
                    },
                    onRetry = comments::retry,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
    CommentsDialogs(
        pendingDelete = state.pendingDelete,
        pendingReport = state.pendingReport,
        isMutating = state.isMutating,
        onDeleteConfirmed = { onEvent(CommentsState.Event.DeleteConfirmed) },
        onDeleteDismissed = { onEvent(CommentsState.Event.DeleteDismissed) },
        onReportConfirmed = { onEvent(CommentsState.Event.ReportConfirmed(it)) },
        onReportDismissed = { onEvent(CommentsState.Event.ReportDismissed) },
    )
}
