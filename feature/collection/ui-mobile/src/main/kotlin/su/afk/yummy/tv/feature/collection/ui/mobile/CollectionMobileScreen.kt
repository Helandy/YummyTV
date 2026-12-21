package su.afk.yummy.tv.feature.collection.ui.mobile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.CollectionAuthorChip
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterCard
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterGrid
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileTitleRowCard
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.collection.CollectionState
import su.afk.yummy.tv.feature.collection.ui.mobile.view.CollectionEngagementPanel
import su.afk.yummy.tv.feature.collection.ui.mobile.view.CollectionMobileHeader
import su.afk.yummy.tv.feature.collection.ui.mobile.view.MobileCollectionEditDialog
import su.afk.yummy.tv.feature.collection.ui.mobile.view.MobileDeleteCollectionDialog
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_load_error
import su.afk.yummy.tv.feature.collection.resources.collection_mobile_title
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CollectionMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        CollectionMobileScreen(CollectionState.State(isLoading = false), emptyFlow()) {}
    }

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun CollectionMobileScreenLoadingPreview() = ScreenPreviewTheme {
    CollectionMobileScreen(CollectionState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun CollectionMobileScreenErrorPreview() = ScreenPreviewTheme {
    CollectionMobileScreen(
        CollectionState.State(
            isLoading = false,
            error = UiText.ComposeRes(Res.string.collection_load_error),
        ),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CollectionMobileScreen(
    state: CollectionState.State,
    effect: Flow<CollectionState.Effect>,
    onEvent: (CollectionState.Event) -> Unit,
) {
    val context = LocalContext.current
    val collection = state.collection

    if (state.isEditDialogVisible) {
        MobileCollectionEditDialog(
            title = state.editTitle,
            description = state.editDescription,
            isPublic = state.editIsPublic,
            isUpdating = state.isUpdating,
            onTitleChanged = { onEvent(CollectionState.Event.EditTitleChanged(it)) },
            onDescriptionChanged = { onEvent(CollectionState.Event.EditDescriptionChanged(it)) },
            onPublicChanged = { onEvent(CollectionState.Event.EditPublicChanged(it)) },
            onConfirm = { onEvent(CollectionState.Event.EditConfirmed) },
            onDismiss = { onEvent(CollectionState.Event.EditDismissed) },
        )
    }
    if (state.isDeleteDialogVisible) {
        MobileDeleteCollectionDialog(
            isDeleting = state.isDeleting,
            onConfirm = { onEvent(CollectionState.Event.DeleteConfirmed) },
            onDismiss = { onEvent(CollectionState.Event.DeleteDismissed) },
        )
    }

    effect.collectAsEffect { event ->
        when (event) {
            is CollectionState.Effect.ShowToast ->
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
        }
    }

    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.collection_mobile_title),
                onBack = { onEvent(CollectionState.Event.BackSelected) },
                actions = {
                    if (collection != null && collection.ownerNickname.isNotBlank()) {
                        CollectionAuthorChip(
                            nickname = collection.ownerNickname,
                            avatarUrl = collection.ownerAvatarUrl,
                            modifier = Modifier
                                .widthIn(max = 180.dp)
                                .padding(end = 8.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onEvent(CollectionState.Event.AuthorSelected) },
                        )
                    }
                },
            )
        },
        isLoading = state.isLoading,
        error = state.error?.asString()?.let { ErrorItem(title = it, message = it) },
        onRetry = { onEvent(CollectionState.Event.RetrySelected) },
        isEmpty = collection?.animes.orEmpty().isEmpty() && !state.isLoading,
        errorContent = state.error?.asString()?.let { message ->
            { _, retry ->
                MobileMessage(
                    title = message,
                    actionLabel = androidStringResource(CoreR.string.common_retry),
                    onAction = retry,
                )
            }
        },
    ) {
        MobilePosterGrid(
            contentPadding = PaddingValues(bottom = MobileBottomBarDefaults.contentBottomPadding),
            singleColumn = state.titleCardLayout == TitleCardLayout.ROW,
        ) {
            if (collection != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CollectionMobileHeader(
                        collection = collection,
                        isOwner = state.isOwner,
                        isMutationLoading = state.isUpdating || state.isDeleting,
                        onEdit = { onEvent(CollectionState.Event.EditSelected) },
                        onDelete = { onEvent(CollectionState.Event.DeleteSelected) },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CollectionEngagementPanel(
                        collection = collection,
                        voting = state.isVoteLoading,
                        onVote = { vote -> onEvent(CollectionState.Event.VoteSelected(vote)) },
                        onCommentsClick = { onEvent(CollectionState.Event.CommentsSelected) },
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(collection.animes, key = { lazyKey("collectionanime", it.id) }) { item ->
                    if (state.titleCardLayout == TitleCardLayout.ROW) {
                        MobileTitleRowCard(
                            title = item.title,
                            posterUrls = item.poster.posterUrls(),
                            description = item.description,
                            year = item.year,
                            rating = item.rating,
                            animeId = item.id,
                            onClick = { onEvent(CollectionState.Event.AnimeSelected(item.id)) },
                        )
                    } else MobilePosterCard(
                        title = item.title,
                        posterUrls = item.poster.posterUrls(),
                        animeId = item.id,
                        rating = item.rating,
                        posterOverlay = {
                            item.year?.let { year ->
                                Text(
                                    text = year.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.inverseSurface,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .background(
                                            MaterialTheme.colorScheme.inverseOnSurface,
                                            RoundedCornerShape(4.dp),
                                        )
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        },
                        onClick = { onEvent(CollectionState.Event.AnimeSelected(item.id)) },
                    )
                }
            }
        }
    }
}
