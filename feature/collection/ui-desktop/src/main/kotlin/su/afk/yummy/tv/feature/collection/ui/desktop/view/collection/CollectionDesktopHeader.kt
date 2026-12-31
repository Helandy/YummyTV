package su.afk.yummy.tv.feature.collection.ui.desktop.view.collection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_comments
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_delete
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_delete_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_description
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_dislike
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_disliked
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_edit
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_edit_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_fallback_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_like
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_liked
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_public
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_save
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_views
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.domain.collection.model.CollectionVote
import su.afk.yummy.tv.feature.collection.CollectionState

@Composable
internal fun CollectionDesktopHeader(
    state: CollectionState.State,
    notice: String,
    onEvent: (CollectionState.Event) -> Unit,
) {
    val collection = state.collection
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DesktopSquareIconButton(
                icon = DesktopIcons.Back,
                contentDescription = stringResource(Res.string.desktop_back),
                onClick = { onEvent(CollectionState.Event.BackSelected) },
                size = 42.dp,
                modifier = Modifier.testTag("collectionBack"),
            )
            Column {
                Text(
                    text = collection?.title ?: stringResource(Res.string.desktop_collection_fallback_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                collection?.ownerNickname?.takeIf { it.isNotBlank() }?.let { author ->
                    Text(
                        text = author,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onEvent(CollectionState.Event.AuthorSelected) },
                    )
                }
            }
        }
        if (state.isOwner) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DesktopTonalPill(
                    text = stringResource(Res.string.desktop_collection_edit),
                    enabled = !state.isUpdating && !state.isDeleting,
                    onClick = { onEvent(CollectionState.Event.EditSelected) },
                    height = 38.dp,
                )
                DesktopTonalPill(
                    text = stringResource(Res.string.desktop_collection_delete),
                    icon = DesktopIcons.Delete,
                    enabled = !state.isUpdating && !state.isDeleting,
                    contentColor = MaterialTheme.colorScheme.error,
                    onClick = { onEvent(CollectionState.Event.DeleteSelected) },
                    height = 38.dp,
                )
            }
        }
    }
    collection?.let {
        val isLiked = it.vote == CollectionVote.LIKE
        val isDisliked = it.vote == CollectionVote.DISLIKE
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DesktopTonalPill(
                text = "${stringResource(
                    if (isLiked) Res.string.desktop_collection_liked else Res.string.desktop_collection_like,
                )} (${it.likesCount})",
                icon = DesktopIcons.Like,
                enabled = !state.isVoteLoading,
                containerColor = if (isLiked) {
                    YummySemanticColors.Like.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (isLiked) YummySemanticColors.Like else MaterialTheme.colorScheme.onSurface,
                onClick = { onEvent(CollectionState.Event.VoteSelected(CollectionVote.LIKE)) },
                height = 36.dp,
                modifier = Modifier.testTag("collectionLike"),
            )
            DesktopTonalPill(
                text = "${stringResource(
                    if (isDisliked) Res.string.desktop_collection_disliked else Res.string.desktop_collection_dislike,
                )} (${it.dislikesCount})",
                enabled = !state.isVoteLoading,
                containerColor = if (isDisliked) {
                    YummySemanticColors.Dislike.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (isDisliked) YummySemanticColors.Dislike else MaterialTheme.colorScheme.onSurface,
                onClick = { onEvent(CollectionState.Event.VoteSelected(CollectionVote.DISLIKE)) },
                height = 36.dp,
                modifier = Modifier.testTag("collectionDislike"),
            )
            DesktopTonalPill(
                text = "${stringResource(Res.string.desktop_collection_comments)} (${it.commentsCount})",
                icon = DesktopIcons.Chat,
                onClick = { onEvent(CollectionState.Event.CommentsSelected) },
                height = 36.dp,
            )
            Text(
                text = "${it.views} ${stringResource(Res.string.desktop_collection_views)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (notice.isNotBlank()) {
        Text(notice, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun CollectionDesktopDialogs(
    state: CollectionState.State,
    onEvent: (CollectionState.Event) -> Unit,
) {
    if (state.isEditDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(CollectionState.Event.EditDismissed) },
            title = { Text(stringResource(Res.string.desktop_collection_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.editTitle,
                        onValueChange = { onEvent(CollectionState.Event.EditTitleChanged(it)) },
                        label = { Text(stringResource(Res.string.desktop_collection_title)) },
                    )
                    OutlinedTextField(
                        value = state.editDescription,
                        onValueChange = { onEvent(CollectionState.Event.EditDescriptionChanged(it)) },
                        label = { Text(stringResource(Res.string.desktop_collection_description)) },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(state.editIsPublic, { onEvent(CollectionState.Event.EditPublicChanged(it)) })
                        Text(stringResource(Res.string.desktop_collection_public))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(CollectionState.Event.EditConfirmed) },
                    enabled = !state.isUpdating && state.editTitle.isNotBlank(),
                ) { Text(stringResource(Res.string.desktop_collection_save)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(CollectionState.Event.EditDismissed) },
                    enabled = !state.isUpdating,
                ) { Text(stringResource(Res.string.desktop_back)) }
            },
        )
    }
    if (state.isDeleteDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(CollectionState.Event.DeleteDismissed) },
            title = { Text(stringResource(Res.string.desktop_collection_delete_question)) },
            text = { Text(state.collection?.title.orEmpty()) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(CollectionState.Event.DeleteConfirmed) },
                    enabled = !state.isDeleting,
                ) {
                    Text(stringResource(Res.string.desktop_collection_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(CollectionState.Event.DeleteDismissed) },
                    enabled = !state.isDeleting,
                ) { Text(stringResource(Res.string.desktop_back)) }
            },
        )
    }
}
