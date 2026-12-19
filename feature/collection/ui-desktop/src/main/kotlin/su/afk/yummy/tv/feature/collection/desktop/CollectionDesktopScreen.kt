package su.afk.yummy.tv.feature.collection.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_comments
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_delete
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_delete_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_description
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_dislike
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_disliked
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_dislikes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_edit
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_edit_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_fallback_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_like
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_liked
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_likes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_public
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_save
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_views
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.domain.collection.model.CollectionVote
import su.afk.yummy.tv.feature.collection.CollectionState

@Composable
fun CollectionDesktopScreen(
    state: CollectionState.State,
    effect: Flow<CollectionState.Effect>,
    onEvent: (CollectionState.Event) -> Unit,
) {
    val collection = state.collection
    var notice by remember(effect) { mutableStateOf("") }
    LaunchedEffect(effect) {
        effect.collect { if (it is CollectionState.Effect.ShowToast) notice = it.message }
    }
    BaseDesktopScreen(
        isLoading = state.isLoading && collection == null,
        isEmpty = !state.isLoading && collection == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(CollectionState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.desktop_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(CollectionState.Event.BackSelected) }, modifier = Modifier.testTag("collectionBack")) { Text(stringResource(Res.string.desktop_back)) }
                    Column {
                        Text(collection?.title ?: stringResource(Res.string.desktop_collection_fallback_title), style = androidx.compose.material3.MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        Text(collection?.ownerNickname.orEmpty(), modifier = Modifier.clickable { onEvent(CollectionState.Event.AuthorSelected) }, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    }
                }
                if (state.isOwner) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onEvent(CollectionState.Event.EditSelected) }, enabled = !state.isUpdating && !state.isDeleting) { Text(stringResource(Res.string.desktop_collection_edit)) }
                    OutlinedButton(onClick = { onEvent(CollectionState.Event.DeleteSelected) }, enabled = !state.isUpdating && !state.isDeleting) { Text(stringResource(Res.string.desktop_collection_delete)) }
                }
            }
            collection?.let {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${it.likesCount} ${stringResource(Res.string.desktop_collection_likes)} · ${it.dislikesCount} ${stringResource(Res.string.desktop_collection_dislikes)} · ${it.views} ${stringResource(Res.string.desktop_collection_views)}")
                    OutlinedButton(onClick = { onEvent(CollectionState.Event.VoteSelected(CollectionVote.LIKE)) }, enabled = !state.isVoteLoading, modifier = Modifier.testTag("collectionLike")) { Text(if (it.vote == CollectionVote.LIKE) stringResource(Res.string.desktop_collection_liked) else stringResource(Res.string.desktop_collection_like)) }
                    OutlinedButton(onClick = { onEvent(CollectionState.Event.VoteSelected(CollectionVote.DISLIKE)) }, enabled = !state.isVoteLoading, modifier = Modifier.testTag("collectionDislike")) { Text(if (it.vote == CollectionVote.DISLIKE) stringResource(Res.string.desktop_collection_disliked) else stringResource(Res.string.desktop_collection_dislike)) }
                    TextButton(onClick = { onEvent(CollectionState.Event.CommentsSelected) }) { Text("${stringResource(Res.string.desktop_collection_comments)} (${it.commentsCount})") }
                }
            }
            if (notice.isNotBlank()) Text(notice)
        },
    ) {
        collection?.let { data ->
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (data.description.isNotBlank()) Text(data.description, modifier = Modifier.padding(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(data.animes, key = { it.id }) { anime ->
                        Column(Modifier.fillMaxWidth().clickable { onEvent(CollectionState.Event.AnimeSelected(anime.id)) }.testTag("collectionAnime_${anime.id}").padding(14.dp)) {
                            Text(anime.title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                            Text(listOfNotNull(anime.year?.toString(), anime.rating?.let { "%.1f".format(it) }).joinToString(" · "), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
    if (state.isEditDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(CollectionState.Event.EditDismissed) },
            title = { Text(stringResource(Res.string.desktop_collection_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(state.editTitle, { onEvent(CollectionState.Event.EditTitleChanged(it)) }, label = { Text(stringResource(Res.string.desktop_collection_title)) })
                    OutlinedTextField(state.editDescription, { onEvent(CollectionState.Event.EditDescriptionChanged(it)) }, label = { Text(stringResource(Res.string.desktop_collection_description)) })
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(state.editIsPublic, { onEvent(CollectionState.Event.EditPublicChanged(it)) }); Text(stringResource(Res.string.desktop_collection_public)) }
                }
            },
            confirmButton = { TextButton(onClick = { onEvent(CollectionState.Event.EditConfirmed) }, enabled = !state.isUpdating && state.editTitle.isNotBlank()) { Text(stringResource(Res.string.desktop_collection_save)) } },
            dismissButton = { TextButton(onClick = { onEvent(CollectionState.Event.EditDismissed) }, enabled = !state.isUpdating) { Text(stringResource(Res.string.desktop_back)) } },
        )
    }
    if (state.isDeleteDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(CollectionState.Event.DeleteDismissed) },
            title = { Text(stringResource(Res.string.desktop_collection_delete_question)) },
            text = { Text(collection?.title.orEmpty()) },
            confirmButton = { TextButton(onClick = { onEvent(CollectionState.Event.DeleteConfirmed) }, enabled = !state.isDeleting) { Text(stringResource(Res.string.desktop_collection_delete)) } },
            dismissButton = { TextButton(onClick = { onEvent(CollectionState.Event.DeleteDismissed) }, enabled = !state.isDeleting) { Text(stringResource(Res.string.desktop_back)) } },
        )
    }
}
