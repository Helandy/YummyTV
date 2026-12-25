package su.afk.yummy.tv.feature.comments.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview
import su.afk.yummy.tv.domain.comments.model.Comment
import su.afk.yummy.tv.domain.comments.model.CommentAuthor
import su.afk.yummy.tv.domain.comments.model.CommentReportReason
import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_delete_message
import su.afk.yummy.tv.feature.comments.resources.comments_delete_title
import su.afk.yummy.tv.feature.comments.resources.comments_report_message
import su.afk.yummy.tv.feature.comments.resources.comments_report_title
import su.afk.yummy.tv.feature.comments.utils.labelRes
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding

@Composable
internal fun CommentsDialogs(
    pendingDelete: Comment?,
    pendingReport: Comment?,
    isMutating: Boolean,
    onDeleteConfirmed: () -> Unit,
    onDeleteDismissed: () -> Unit,
    onReportConfirmed: (CommentReportReason) -> Unit,
    onReportDismissed: () -> Unit,
) {
    if (pendingDelete != null) {
        val confirmFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { confirmFocusRequester.requestFocus() }
        TvAlertDialog(
            onDismissRequest = { if (!isMutating) onDeleteDismissed() },
            title = { Text(stringResource(Res.string.comments_delete_title)) },
            text = { Text(stringResource(Res.string.comments_delete_message)) },
            buttons = {
                TvDialogButton(onClick = onDeleteDismissed, enabled = !isMutating) {
                    Text(androidStringResource(CoreR.string.common_cancel))
                }
                TvDialogButton(
                    onClick = onDeleteConfirmed,
                    enabled = !isMutating,
                    destructive = true,
                    modifier = Modifier.focusRequester(confirmFocusRequester),
                ) {
                    Text(androidStringResource(CoreR.string.common_delete))
                }
            },
        )
    }
    if (pendingReport != null) {
        val firstReasonFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { firstReasonFocusRequester.requestFocus() }
        TvAlertDialog(
            onDismissRequest = { if (!isMutating) onReportDismissed() },
            title = { Text(stringResource(Res.string.comments_report_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Res.string.comments_report_message))
                    CommentReportReason.entries.forEachIndexed { index, reason ->
                        TvDialogButton(
                            onClick = { onReportConfirmed(reason) },
                            enabled = !isMutating,
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstReasonFocusRequester)
                            } else {
                                Modifier
                            },
                        ) {
                            Text(stringResource(reason.labelRes()))
                        }
                    }
                }
            },
            buttons = {
                TvDialogButton(onClick = onReportDismissed, enabled = !isMutating) {
                    Text(androidStringResource(CoreR.string.common_cancel))
                }
            },
        )
    }
}

private val PreviewComment = Comment(
    id = 1,
    author = CommentAuthor(1, "etozhesandy", null, null, null),
    text = "Отличная серия!",
    createdAtEpochSeconds = 1_700_000_000L,
    parentId = null,
    childrenCount = 0,
    likes = 5,
    dislikes = 0,
    vote = CommentVote.NEUTRAL,
    roles = emptyList(),
    deletedAtEpochSeconds = null,
)

@TvScreenPreview
@Composable
private fun CommentsDeleteDialogTvPreview() = ScreenPreviewTheme {
    CommentsDialogs(
        pendingDelete = PreviewComment,
        pendingReport = null,
        isMutating = false,
        onDeleteConfirmed = {},
        onDeleteDismissed = {},
        onReportConfirmed = {},
        onReportDismissed = {},
    )
}

@TvScreenPreview
@Composable
private fun CommentsReportDialogTvPreview() = ScreenPreviewTheme {
    CommentsDialogs(
        pendingDelete = null,
        pendingReport = PreviewComment,
        isMutating = false,
        onDeleteConfirmed = {},
        onDeleteDismissed = {},
        onReportConfirmed = {},
        onReportDismissed = {},
    )
}
