package su.afk.yummy.tv.feature.collection.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopListRowCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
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
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.collection.model.CollectionVote
import su.afk.yummy.tv.feature.collection.CollectionState

@Composable
fun CollectionDesktopScreen(
    state: CollectionState.State,
    effect: Flow<CollectionState.Effect>,
    onEvent: (CollectionState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val collection = state.collection
    var notice by remember(effect) { mutableStateOf("") }
    LaunchedEffect(effect) {
        effect.collect { if (it is CollectionState.Effect.ShowToast) notice = it.message.effectText() }
    }
    BaseDesktopScreen(
        isLoading = state.isLoading && collection == null,
        isEmpty = !state.isLoading && collection == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(CollectionState.Event.RetrySelected) },
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.desktop_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        topBar = {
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DesktopTonalPill(
                        text = "${if (it.vote == CollectionVote.LIKE) stringResource(Res.string.desktop_collection_liked) else stringResource(Res.string.desktop_collection_like)} (${it.likesCount})",
                        icon = DesktopIcons.Like,
                        enabled = !state.isVoteLoading,
                        containerColor = if (it.vote == CollectionVote.LIKE) YummySemanticColors.Like.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (it.vote == CollectionVote.LIKE) YummySemanticColors.Like else MaterialTheme.colorScheme.onSurface,
                        onClick = { onEvent(CollectionState.Event.VoteSelected(CollectionVote.LIKE)) },
                        height = 36.dp,
                        modifier = Modifier.testTag("collectionLike"),
                    )
                    DesktopTonalPill(
                        text = "${if (it.vote == CollectionVote.DISLIKE) stringResource(Res.string.desktop_collection_disliked) else stringResource(Res.string.desktop_collection_dislike)} (${it.dislikesCount})",
                        enabled = !state.isVoteLoading,
                        containerColor = if (it.vote == CollectionVote.DISLIKE) YummySemanticColors.Dislike.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (it.vote == CollectionVote.DISLIKE) YummySemanticColors.Dislike else MaterialTheme.colorScheme.onSurface,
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
        },
    ) {
        collection?.let { data ->
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (data.description.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.widthIn(max = 920.dp),
                    ) {
                        Text(
                            text = data.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    }
                }
                val grid = rememberLazyGridState(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
                LaunchedEffect(grid) {
                    snapshotFlow { grid.firstVisibleItemIndex to grid.firstVisibleItemScrollOffset }
                        .collect { (index, offset) -> onEvent(CollectionState.Event.GridScrolled(index, offset)) }
                }
                val rows = state.titleCardLayout == TitleCardLayout.ROW
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        columns = if (rows) GridCells.Fixed(1) else GridCells.Adaptive(cardSize.dp),
                        state = grid,
                        modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(data.animes, key = { it.id }) { anime ->
                            val open = { onEvent(CollectionState.Event.AnimeSelected(anime.id)) }
                            val tag = Modifier.testTag("collectionAnime_${anime.id}")
                            val posterUrl = anime.poster?.big ?: anime.poster?.medium ?: anime.poster?.small
                            if (rows) {
                                DesktopListRowCard(
                                    title = anime.title,
                                    posterUrl = posterUrl,
                                    year = anime.year?.toString().orEmpty(),
                                    rating = anime.rating,
                                    subtitle = anime.description.take(120),
                                    onClick = open,
                                    modifier = tag,
                                )
                            } else {
                                DesktopPosterCard(
                                    title = anime.title,
                                    posterUrl = posterUrl,
                                    rating = anime.rating,
                                    year = anime.year?.toString().orEmpty(),
                                    modifier = tag,
                                    onClick = open,
                                )
                            }
                        }
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(grid),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    )
                }
            }
        }
    }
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
            text = { Text(collection?.title.orEmpty()) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(CollectionState.Event.DeleteConfirmed) },
                    enabled = !state.isDeleting,
                ) { Text(stringResource(Res.string.desktop_collection_delete), color = MaterialTheme.colorScheme.error) }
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
