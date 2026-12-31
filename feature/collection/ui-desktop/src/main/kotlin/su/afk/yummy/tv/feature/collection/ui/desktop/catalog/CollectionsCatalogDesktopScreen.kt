package su.afk.yummy.tv.feature.collection.ui.desktop.catalog

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCollectionCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_create_confirm
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_create_progress
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_description
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_public
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_sort_best
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_sort_new
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_sort_old
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collections
import su.afk.yummy.tv.core.designsystem.desktop.desktop_create_collection
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.collection.model.CollectionSort
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogState

@Composable
fun CollectionsCatalogDesktopScreen(
    state: CollectionsCatalogState.State,
    effect: Flow<CollectionsCatalogState.Effect>,
    onEvent: (CollectionsCatalogState.Event) -> Unit,
    canGoBack: Boolean = false,
) {
    val items = state.items.collectAsLazyPagingItems()
    val gridState = rememberLazyGridState()
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { if (it is CollectionsCatalogState.Effect.ShowToast) notice = it.message.effectText() }
    }
    BaseDesktopScreen(
        isLoading = items.loadState.refresh is LoadState.Loading && items.itemCount == 0,
        isEmpty =
        items.loadState.refresh !is LoadState.Loading && items.itemCount == 0 &&
            items.loadState.refresh !is LoadState.Error,
        error = if (items.loadState.refresh is LoadState.Error &&
            items.itemCount == 0
        ) {
            stringResource(Res.string.desktop_error)
        } else {
            null
        },
        onRetry = {
            items.retry()
            onEvent(CollectionsCatalogState.Event.RetrySelected)
        },
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.desktop_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (canGoBack) {
                        DesktopSquareIconButton(
                            icon = DesktopIcons.Back,
                            contentDescription = stringResource(Res.string.desktop_back),
                            onClick = { onEvent(CollectionsCatalogState.Event.BackSelected) },
                            size = 40.dp,
                        )
                    }
                    Text(
                        text = stringResource(Res.string.desktop_collections),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CollectionSort.entries.forEach { sort ->
                        val label = when (sort) {
                            CollectionSort.NEW -> stringResource(Res.string.desktop_collection_sort_new)
                            CollectionSort.BEST -> stringResource(Res.string.desktop_collection_sort_best)
                            CollectionSort.OLD -> stringResource(Res.string.desktop_collection_sort_old)
                        }
                        DesktopFilterPill(
                            text = label,
                            selected = sort == state.sort,
                            onClick = { onEvent(CollectionsCatalogState.Event.SortSelected(sort)) },
                        )
                    }
                    DesktopPrimaryPill(
                        text = stringResource(Res.string.desktop_create_collection),
                        onClick = { onEvent(CollectionsCatalogState.Event.CreateSelected) },
                        height = 36.dp,
                        modifier = Modifier.testTag("createCollection"),
                    )
                }
            }
            notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(380.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(
                    count = items.itemCount,
                    key = { index -> items.peek(index)?.id ?: "collection_$index" },
                ) { index ->
                    val item = items[index] ?: return@items
                    DesktopCollectionCard(
                        title = item.title,
                        posterUrls = item.posterUrls.ifEmpty { listOfNotNull(item.posterUrl) },
                        likesCount = item.likesCount,
                        viewsCount = item.viewsCount,
                        onClick = { onEvent(CollectionsCatalogState.Event.CollectionSelected(item.id)) },
                        modifier = Modifier.testTag("collection_${item.id}"),
                    )
                }
                if (items.loadState.append is LoadState.Loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
                if (items.loadState.append is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(
                                onClick = items::retry,
                                modifier = Modifier.testTag("retryCollectionsPage"),
                            ) {
                                Text(stringResource(Res.string.desktop_retry))
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(gridState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
    if (state.isCreateDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(CollectionsCatalogState.Event.CreateDismissed) },
            title = { Text(stringResource(Res.string.desktop_create_collection)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.createTitle,
                        onValueChange = { onEvent(CollectionsCatalogState.Event.CreateTitleChanged(it)) },
                        label = { Text(stringResource(Res.string.desktop_collection_title)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = state.createDescription,
                        onValueChange = { onEvent(CollectionsCatalogState.Event.CreateDescriptionChanged(it)) },
                        label = { Text(stringResource(Res.string.desktop_collection_description)) },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.isCreatePublic,
                            onCheckedChange = { onEvent(CollectionsCatalogState.Event.CreatePublicChanged(it)) },
                        )
                        Text(stringResource(Res.string.desktop_collection_public))
                    }
                    if (state.isCreating) Text(stringResource(Res.string.desktop_collection_create_progress))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(CollectionsCatalogState.Event.CreateConfirmed) },
                    enabled = !state.isCreating && state.createTitle.isNotBlank(),
                ) {
                    Text(stringResource(Res.string.desktop_collection_create_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(CollectionsCatalogState.Event.CreateDismissed) },
                    enabled = !state.isCreating,
                ) {
                    Text(stringResource(Res.string.desktop_back))
                }
            },
        )
    }
}
