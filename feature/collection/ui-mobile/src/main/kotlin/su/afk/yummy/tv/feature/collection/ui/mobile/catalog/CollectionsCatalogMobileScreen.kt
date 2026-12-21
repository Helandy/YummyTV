package su.afk.yummy.tv.feature.collection.ui.mobile.catalog

import su.afk.yummy.tv.core.model.text.effectText
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.CollectionStatBadges
import su.afk.yummy.tv.core.designsystem.components.ErrorBanner
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.mobile.MobileSwipeableTabsPager
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileCollectionCard
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterGrid
import su.afk.yummy.tv.core.designsystem.mobile.rememberMobileSwipeableTabsState
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileSectionLoading
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.paging.safeItemKey
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.domain.collection.model.CollectionSort
import su.afk.yummy.tv.feature.collection.catalog.CollectionsCatalogState
import su.afk.yummy.tv.feature.collection.ui.mobile.view.CollectionsSortSelector
import su.afk.yummy.tv.feature.collection.ui.mobile.view.CreateCollectionDialog
import su.afk.yummy.tv.feature.collection.resources.Res
import su.afk.yummy.tv.feature.collection.resources.collection_catalog_title
@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CollectionsCatalogMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        CollectionsCatalogMobileScreen(CollectionsCatalogState.State(), emptyFlow()) {}
    }

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CollectionsCatalogMobileScreen(
    state: CollectionsCatalogState.State,
    effect: Flow<CollectionsCatalogState.Effect>,
    onEvent: (CollectionsCatalogState.Event) -> Unit,
) {
    val context = LocalContext.current
    val pagingItems = state.items.collectAsLazyPagingItems()
    val refreshState = pagingItems.loadState.refresh
    val appendState = pagingItems.loadState.append
    val initialError = (refreshState as? LoadState.Error)
        ?.takeIf { pagingItems.itemCount == 0 }
        ?.error
        ?.uiMessage()
    val gridState = rememberLazyGridState()
    val sorts = CollectionSort.entries
    val tabsState = rememberMobileSwipeableTabsState(
        selectedPage = sorts.indexOf(state.sort).coerceAtLeast(0),
        pageCount = sorts.size,
        onPageSelected = { page ->
            sorts.getOrNull(page)?.let { onEvent(CollectionsCatalogState.Event.SortSelected(it)) }
        },
    )

    effect.collectAsEffect { event ->
        when (event) {
            is CollectionsCatalogState.Effect.ShowToast ->
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
        }
    }

    if (state.isCreateDialogVisible) {
        CreateCollectionDialog(
            title = state.createTitle,
            description = state.createDescription,
            isPublic = state.isCreatePublic,
            isCreating = state.isCreating,
            onTitleChanged = {
                onEvent(CollectionsCatalogState.Event.CreateTitleChanged(it))
            },
            onDescriptionChanged = {
                onEvent(CollectionsCatalogState.Event.CreateDescriptionChanged(it))
            },
            onPublicChanged = {
                onEvent(CollectionsCatalogState.Event.CreatePublicChanged(it))
            },
            onConfirm = { onEvent(CollectionsCatalogState.Event.CreateConfirmed) },
            onDismiss = { onEvent(CollectionsCatalogState.Event.CreateDismissed) },
        )
    }

    BaseScreen(
        contentModifier = Modifier.navigationBarsPadding(),
        isScroll = false,
        topBar = {
            MobileTopBar(
                title = stringResource(Res.string.collection_catalog_title),
                onBack = { onEvent(CollectionsCatalogState.Event.BackSelected) },
            )
            CollectionsSortSelector(
                selectedSort = state.sort,
                onSortSelected = { tabsState.selectPage(sorts.indexOf(it)) },
                transition = tabsState::tabTransition,
            )
        },
        isLoading = refreshState is LoadState.Loading && pagingItems.itemCount == 0,
        error = initialError?.let { ErrorItem(title = it, message = it) },
        onRetry = {
            onEvent(CollectionsCatalogState.Event.RetrySelected)
            pagingItems.retry()
        },
        errorContent = initialError?.let { message ->
            { _, retry ->
                MobileMessage(
                    title = message,
                    actionLabel = androidStringResource(CoreR.string.common_retry),
                    onAction = retry,
                )
            }
        },
    ) {
        MobileSwipeableTabsPager(
            state = tabsState,
            key = { page -> sorts[page].name },
        ) { page ->
            if (page != sorts.indexOf(state.sort)) {
                MobileSectionLoading()
                return@MobileSwipeableTabsPager
            }
            MobilePosterGrid(
                contentPadding = PaddingValues(bottom = 80.dp),
                state = gridState,
                minCellWidth = 300.dp,
            ) {
                val error = (appendState as? LoadState.Error)?.error
                if (error != null && pagingItems.itemCount > 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorBanner(
                            message = error.uiMessage(),
                            onRetry = { pagingItems.retry() },
                        )
                    }
                }
                items(
                    count = pagingItems.itemCount,
                    key = pagingItems.safeItemKey("collection") { it.id },
                ) { index ->
                    pagingItems.getOrNull(index)?.let { item ->
                        MobileCollectionCard(
                            title = item.title,
                            posterUrls = item.posterUrls.ifEmpty { listOfNotNull(item.posterUrl) },
                            badge = {
                                CollectionStatBadges(
                                    likes = item.likesCount,
                                    views = item.viewsCount,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp),
                                )
                            },
                            onClick = {
                                onEvent(CollectionsCatalogState.Event.CollectionSelected(item.id))
                            },
                        )
                    }
                }
                if (appendState is LoadState.Loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }
    }
}
