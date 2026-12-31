package su.afk.yummy.tv.feature.comments.ui.desktop.view.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_answer
import su.afk.yummy.tv.core.designsystem.desktop.community_cancel
import su.afk.yummy.tv.core.designsystem.desktop.community_comment
import su.afk.yummy.tv.core.designsystem.desktop.community_confirm_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_report_flood
import su.afk.yummy.tv.core.designsystem.desktop.community_report_insult
import su.afk.yummy.tv.core.designsystem.desktop.community_report_offtopic
import su.afk.yummy.tv.core.designsystem.desktop.community_report_other
import su.afk.yummy.tv.core.designsystem.desktop.community_report_spam
import su.afk.yummy.tv.core.designsystem.desktop.community_report_spoiler
import su.afk.yummy.tv.core.designsystem.desktop.community_report_title
import su.afk.yummy.tv.core.designsystem.desktop.community_send
import su.afk.yummy.tv.core.designsystem.desktop.community_sign_in
import su.afk.yummy.tv.domain.comments.model.CommentReportReason
import su.afk.yummy.tv.feature.comments.CommentsState

@Composable
internal fun CommentsDesktopComposer(
    state: CommentsState.State,
    isLoading: Boolean,
    onEvent: (CommentsState.Event) -> Unit,
) {
    if (!state.isSignedIn) {
        Text(stringResource(Res.string.community_sign_in))
        return
    }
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

@Composable
internal fun CommentsDesktopDialogs(
    state: CommentsState.State,
    onEvent: (CommentsState.Event) -> Unit,
) {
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
