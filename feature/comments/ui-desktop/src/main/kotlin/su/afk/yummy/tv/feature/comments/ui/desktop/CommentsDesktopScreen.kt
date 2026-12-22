package su.afk.yummy.tv.feature.comments.ui.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import su.afk.yummy.tv.core.designsystem.desktop.community_answer
import su.afk.yummy.tv.core.designsystem.desktop.community_best
import su.afk.yummy.tv.core.designsystem.desktop.community_cancel
import su.afk.yummy.tv.core.designsystem.desktop.community_close
import su.afk.yummy.tv.core.designsystem.desktop.community_comment
import su.afk.yummy.tv.core.designsystem.desktop.community_confirm_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_details
import su.afk.yummy.tv.core.designsystem.desktop.community_empty
import su.afk.yummy.tv.core.designsystem.desktop.community_error
import su.afk.yummy.tv.core.designsystem.desktop.community_newest
import su.afk.yummy.tv.core.designsystem.desktop.community_oldest
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.community_report_flood
import su.afk.yummy.tv.core.designsystem.desktop.community_report_insult
import su.afk.yummy.tv.core.designsystem.desktop.community_report_offtopic
import su.afk.yummy.tv.core.designsystem.desktop.community_report_other
import su.afk.yummy.tv.core.designsystem.desktop.community_report_spam
import su.afk.yummy.tv.core.designsystem.desktop.community_report_spoiler
import su.afk.yummy.tv.core.designsystem.desktop.community_report_title
import su.afk.yummy.tv.core.designsystem.desktop.community_send
import su.afk.yummy.tv.core.designsystem.desktop.community_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.comments.model.CommentReportReason
import su.afk.yummy.tv.domain.comments.model.CommentSort
import su.afk.yummy.tv.feature.comments.CommentsState
import su.afk.yummy.tv.feature.comments.ui.desktop.view.CommentRowCard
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
            ) {
                Text(stringResource(sortRes))
            }
            TextButton(
                onClick = {
                    pagingItems.refresh()
                    onEvent(CommentsState.Event.RefreshSelected)
                },
                modifier = Modifier.testTag("discussion_refresh"),
                enabled = !isLoading,
            ) {
                Text(stringResource(Res.string.community_refresh))
            }
            TextButton(
                onClick = { onEvent(CommentsState.Event.BackSelected) },
                modifier = Modifier.testTag("discussion_close"),
            ) {
                Text(stringResource(Res.string.community_close))
            }
        }

        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (isError) {
            Text(stringResource(Res.string.community_error), color = MaterialTheme.colorScheme.error)
            TextButton(
                onClick = {
                    if (state.error != null) onEvent(CommentsState.Event.RetrySelected)
                    else pagingItems.retry()
                },
                modifier = Modifier.testTag("commentsRetry"),
            ) { Text(stringResource(Res.string.desktop_retry)) }
        }
        toastMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }

        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isError && !isLoading && pagingItems.itemCount == 0 && state.prependedComments.isEmpty()) {
                item { Text(stringResource(Res.string.community_empty)) }
            }

            items(state.prependedComments.size, key = { "prep_${state.prependedComments[it].comment.id}" }) { idx ->
                val raw = state.prependedComments[idx]
                raw.resolve(state)?.let { item ->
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

        if (!state.isSignedIn) {
            Text(stringResource(Res.string.community_sign_in))
        } else {
            OutlinedTextField(
                value = state.composerText,
                onValueChange = { onEvent(CommentsState.Event.ComposerTextChanged(it)) },
                modifier = Modifier.fillMaxWidth().testTag("discussion_text"),
                enabled = !isLoading,
                maxLines = 4,
                label = {
                    Text(
                        stringResource(
                            if (state.composerMode is CommentsState.ComposerMode.Reply) {
                                Res.string.community_answer
                            } else {
                                Res.string.community_comment
                            },
                        ),
                    )
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onEvent(CommentsState.Event.SubmitSelected) },
                    modifier = Modifier.testTag("discussion_post"),
                    enabled = !isLoading && state.composerText.isNotBlank(),
                ) {
                    Text(stringResource(Res.string.community_send))
                }
                if (state.composerMode !is CommentsState.ComposerMode.New) {
                    TextButton(onClick = { onEvent(CommentsState.Event.ComposerCancelled) }) {
                        Text(stringResource(Res.string.community_cancel))
                    }
                }
            }
        }
    }

    state.pendingDelete?.let {
        AlertDialog(
            onDismissRequest = { onEvent(CommentsState.Event.DeleteDismissed) },
            title = { Text(stringResource(Res.string.community_confirm_delete)) },
            text = { Text(it.text.take(160)) },
            confirmButton = {
                TextButton(onClick = { onEvent(CommentsState.Event.DeleteConfirmed) }) {
                    Text(stringResource(Res.string.community_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(CommentsState.Event.DeleteDismissed) }) {
                    Text(stringResource(Res.string.community_cancel))
                }
            },
        )
    }

    if (state.pendingReport != null) {
        AlertDialog(
            onDismissRequest = { if (!state.isMutating) onEvent(CommentsState.Event.ReportDismissed) },
            title = { Text(stringResource(Res.string.community_report_title)) },
            text = {
                Column {
                    CommentReportReason.entries.forEach { reason ->
                        val label = when (reason) {
                            CommentReportReason.SPAM -> Res.string.community_report_spam
                            CommentReportReason.INSULT -> Res.string.community_report_insult
                            CommentReportReason.SPOILER -> Res.string.community_report_spoiler
                            CommentReportReason.FLOOD -> Res.string.community_report_flood
                            CommentReportReason.OFFTOPIC -> Res.string.community_report_offtopic
                            CommentReportReason.OTHER -> Res.string.community_report_other
                        }
                        TextButton(
                            onClick = { onEvent(CommentsState.Event.ReportConfirmed(reason)) },
                            enabled = !state.isMutating,
                            modifier = Modifier.fillMaxWidth().testTag("discussion_report_${reason.name.lowercase()}"),
                        ) { Text(stringResource(label)) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { onEvent(CommentsState.Event.ReportDismissed) },
                    enabled = !state.isMutating,
                ) { Text(stringResource(Res.string.community_cancel)) }
            },
        )
    }

}
