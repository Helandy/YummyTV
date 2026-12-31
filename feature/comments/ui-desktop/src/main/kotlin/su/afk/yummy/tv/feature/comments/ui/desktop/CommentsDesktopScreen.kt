package su.afk.yummy.tv.feature.comments.ui.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_best
import su.afk.yummy.tv.core.designsystem.desktop.community_close
import su.afk.yummy.tv.core.designsystem.desktop.community_details
import su.afk.yummy.tv.core.designsystem.desktop.community_empty
import su.afk.yummy.tv.core.designsystem.desktop.community_error
import su.afk.yummy.tv.core.designsystem.desktop.community_newest
import su.afk.yummy.tv.core.designsystem.desktop.community_oldest
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.comments.model.CommentSort
import su.afk.yummy.tv.feature.comments.CommentsState
import su.afk.yummy.tv.feature.comments.ui.desktop.view.CommentRowCard
import su.afk.yummy.tv.feature.comments.ui.desktop.view.dialogs.CommentsDesktopComposer
import su.afk.yummy.tv.feature.comments.ui.desktop.view.dialogs.CommentsDesktopDialogs
import su.afk.yummy.tv.feature.comments.utils.buildVisibleComments
import su.afk.yummy.tv.feature.comments.utils.resolve

@Composable
fun CommentsDesktopScreen(
    state: CommentsState.State,
    effect: Flow<CommentsState.Effect>,
    onEvent: (CommentsState.Event) -> Unit,
) {
    val pagingItems = state.comments.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val visibleComments = remember(
        state.prependedComments,
        state.commentOverlays,
        state.deletedCommentIds,
        pagingItems.itemSnapshotList.items,
    ) {
        buildVisibleComments(state, pagingItems.itemSnapshotList.items)
    }
    LaunchedEffect(visibleComments) {
        onEvent(CommentsState.Event.VisibleCommentsChanged(visibleComments))
    }

    LaunchedEffect(effect) {
        effect.collect { item ->
            when (item) {
                is CommentsState.Effect.ShowToast -> toastMessage = item.message.effectText()
            }
        }
    }

    val isLoading = pagingItems.loadState.refresh is LoadState.Loading || state.isMutating
    val isError = pagingItems.loadState.refresh is LoadState.Error || state.error != null

    val sortRes = when (state.sort) {
        CommentSort.NEW -> Res.string.community_newest
        CommentSort.BEST -> Res.string.community_best
        CommentSort.OLD -> Res.string.community_oldest
    }
    val nextSort = when (state.sort) {
        CommentSort.BEST -> CommentSort.NEW
        CommentSort.NEW -> CommentSort.OLD
        CommentSort.OLD -> CommentSort.BEST
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.hasDetailsAction) {
                TextButton(
                    onClick = { onEvent(CommentsState.Event.DetailsSelected) },
                    modifier = Modifier.testTag("discussionDetails"),
                ) { Text(stringResource(Res.string.community_details)) }
            }
            TextButton(
                onClick = { onEvent(CommentsState.Event.SortSelected(nextSort)) },
                modifier = Modifier.testTag("discussion_sort"),
                enabled = !isLoading,
            ) { Text(stringResource(sortRes)) }
            TextButton(
                onClick = {
                    pagingItems.refresh()
                    onEvent(CommentsState.Event.RefreshSelected)
                },
                modifier = Modifier.testTag("discussion_refresh"),
                enabled = !isLoading,
            ) { Text(stringResource(Res.string.community_refresh)) }
            TextButton(
                onClick = { onEvent(CommentsState.Event.BackSelected) },
                modifier = Modifier.testTag("discussion_close"),
            ) { Text(stringResource(Res.string.community_close)) }
        }

        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (isError) {
            Text(stringResource(Res.string.community_error), color = MaterialTheme.colorScheme.error)
            TextButton(
                onClick = {
                    if (state.error != null) onEvent(CommentsState.Event.RetrySelected) else pagingItems.retry()
                },
                modifier = Modifier.testTag("commentsRetry"),
            ) { Text(stringResource(Res.string.desktop_retry)) }
        }
        toastMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val isEmptyList = pagingItems.itemCount == 0 && state.prependedComments.isEmpty()
            if (!isError && !isLoading && isEmptyList) {
                item { Text(stringResource(Res.string.community_empty)) }
            }

            items(state.prependedComments.size, key = { "prep_${state.prependedComments[it].comment.id}" }) { idx ->
                state.prependedComments[idx].resolve(state)?.let { item ->
                    CommentRowCard(item = item, state = state, isLoading = isLoading, onEvent = onEvent)
                }
            }

            items(pagingItems.itemCount) { index ->
                val raw = pagingItems[index] ?: return@items
                if (state.prependedComments.none { it.comment.id == raw.comment.id }) {
                    raw.resolve(state)?.let { item ->
                        CommentRowCard(item = item, state = state, isLoading = isLoading, onEvent = onEvent)
                    }
                }
            }
        }

        CommentsDesktopComposer(state = state, isLoading = isLoading, onEvent = onEvent)
    }

    CommentsDesktopDialogs(state = state, onEvent = onEvent)
}
