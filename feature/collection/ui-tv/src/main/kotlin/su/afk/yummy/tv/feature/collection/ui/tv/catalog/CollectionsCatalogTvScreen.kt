package su.afk.yummy.tv.feature.collection.ui.tv.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogState
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_catalog_tv_empty
import su.afk.yummy.tv.feature.collection.ui.tv.view.CollectionsCatalogGrid
import su.afk.yummy.tv.feature.collection.ui.tv.view.CollectionsCatalogMessage

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun CollectionsCatalogTvScreenDefaultPreview() = ScreenPreviewTheme {
    CollectionsCatalogTvScreen(CollectionsCatalogState.State(), emptyFlow()) {}
}

@Composable
fun CollectionsCatalogTvScreen(
    state: CollectionsCatalogState.State,
    effect: Flow<CollectionsCatalogState.Effect>,
    onEvent: (CollectionsCatalogState.Event) -> Unit,
) {
    val items = state.items.collectAsLazyPagingItems()
    val refreshState = items.loadState.refresh
    val appendState = items.loadState.append
    val itemCount = items.itemCount
    val snapshotItems = items.itemSnapshotList.items
    val isLoading = refreshState is LoadState.Loading
    val initialError = (refreshState as? LoadState.Error)
        ?.takeIf { itemCount == 0 }
        ?.error
        ?.uiMessage()
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
    val loadingFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    val sortFocusRequester = remember { FocusRequester() }
    // После первой загрузки сетку (с чипами сортировки) не заменяем экраном загрузки при смене сортировки.
    var hasLoadedContent by remember { mutableStateOf(false) }
    val itemIds = remember(snapshotItems) { snapshotItems.map { it.id } }
    val itemFocusRequesters = remember(itemCount) { List(itemCount) { FocusRequester() } }
    var lastFocusedItemId by rememberSaveable { mutableIntStateOf(0) }
    var focusContentAfterInitialLoad by remember { mutableStateOf(false) }
    val focusedIndex = remember(itemIds, lastFocusedItemId) {
        itemIds.indexOf(lastFocusedItemId).takeIf { it >= 0 } ?: 0
    }
    val preferredContentFocusRequester = when {
        itemCount > 0 -> itemFocusRequesters.getOrNull(focusedIndex)
        hasLoadedContent -> sortFocusRequester
        isLoading -> loadingFocusRequester
        initialError != null -> retryFocusRequester
        else -> null
    }
    val shouldShowEmpty = !isLoading && initialError == null && itemCount == 0

    DisposableEffect(preferredContentFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredContentFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }

    LaunchedEffect(itemCount) {
        if (itemCount > 0) hasLoadedContent = true
    }

    LaunchedEffect(isLoading, itemCount) {
        if (isLoading && itemCount == 0) {
            focusContentAfterInitialLoad = true
        }
    }

    LaunchedEffect(
        focusContentAfterInitialLoad,
        isLoading,
        itemIds,
        focusedIndex,
        itemFocusRequesters,
    ) {
        if (!focusContentAfterInitialLoad || isLoading || itemIds.isEmpty()) {
            return@LaunchedEffect
        }
        val focusRequester = itemFocusRequesters.getOrNull(focusedIndex) ?: return@LaunchedEffect
        if (requestFocusUntilTimeout(focusRequester)) {
            focusContentAfterInitialLoad = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoading && itemCount == 0 && !hasLoadedContent -> TvLoadingScreen(
                modifier = Modifier
                    .focusRequester(loadingFocusRequester)
                    .focusable(),
            )

            initialError != null && !hasLoadedContent -> CollectionsCatalogMessage(
                message = initialError,
                onRetry = {
                    onEvent(CollectionsCatalogState.Event.RetrySelected)
                    items.retry()
                },
                retryFocusRequester = retryFocusRequester,
            )

            shouldShowEmpty && !hasLoadedContent -> TvStateMessage(
                title = stringResource(Res.string.collection_catalog_tv_empty),
            )

            else -> CollectionsCatalogGrid(
                pagingItems = items,
                isLoadingMore = appendState is LoadState.Loading,
                selectedSort = state.sort,
                sortFocusRequester = sortFocusRequester,
                onSortSelected = { onEvent(CollectionsCatalogState.Event.SortSelected(it)) },
                itemFocusRequesters = itemFocusRequesters,
                onCollectionSelected = {
                    onEvent(CollectionsCatalogState.Event.CollectionSelected(it))
                },
                onCollectionFocused = { lastFocusedItemId = it },
            )
        }
    }
}
