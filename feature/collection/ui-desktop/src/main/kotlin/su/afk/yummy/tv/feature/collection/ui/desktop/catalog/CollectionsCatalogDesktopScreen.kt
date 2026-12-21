package su.afk.yummy.tv.feature.collection.ui.desktop.catalog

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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_create_confirm
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_create_progress
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_description
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_likes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_loading
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_public
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_sort_best
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_sort_new
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_sort_old
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collection_views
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
) {
    val items = state.items.collectAsLazyPagingItems()
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { if (it is CollectionsCatalogState.Effect.ShowToast) notice = it.message.effectText() }
    }
    BaseDesktopScreen(
        isLoading = items.loadState.refresh is LoadState.Loading && items.itemCount == 0,
        isEmpty = items.loadState.refresh !is LoadState.Loading && items.itemCount == 0 && items.loadState.refresh !is LoadState.Error,
        error = if (items.loadState.refresh is LoadState.Error && items.itemCount == 0) stringResource(Res.string.desktop_error) else null,
        onRetry = { items.retry(); onEvent(CollectionsCatalogState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.desktop_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(CollectionsCatalogState.Event.BackSelected) }) { Text(stringResource(Res.string.desktop_back)) }
                    Text(stringResource(Res.string.desktop_collections), style = androidx.compose.material3.MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CollectionSort.entries.forEach { sort ->
                        val label = when (sort) {
                            CollectionSort.NEW -> stringResource(Res.string.desktop_collection_sort_new)
                            CollectionSort.BEST -> stringResource(Res.string.desktop_collection_sort_best)
                            CollectionSort.OLD -> stringResource(Res.string.desktop_collection_sort_old)
                        }
                        FilterChip(selected = sort == state.sort, onClick = { onEvent(CollectionsCatalogState.Event.SortSelected(sort)) }, label = { Text(label) })
                    }
                    Button(onClick = { onEvent(CollectionsCatalogState.Event.CreateSelected) }, modifier = Modifier.testTag("createCollection")) { Text(stringResource(Res.string.desktop_create_collection)) }
                }
            }
            notice?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items.itemCount) { index ->
                val item = items[index] ?: return@items
                Column(Modifier.fillMaxWidth().clickable { onEvent(CollectionsCatalogState.Event.CollectionSelected(item.id)) }.testTag("collection_${item.id}").padding(14.dp)) {
                    Text(item.title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    if (item.description.isNotBlank()) Text(item.description, maxLines = 2)
                    Text("${item.likesCount} ${stringResource(Res.string.desktop_collection_likes)} · ${item.viewsCount} ${stringResource(Res.string.desktop_collection_views)}", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                }
            }
            if (items.loadState.append is LoadState.Loading) item { Text(stringResource(Res.string.desktop_collection_loading), modifier = Modifier.padding(16.dp)) }
            if (items.loadState.append is LoadState.Error) item {
                TextButton(onClick = items::retry, modifier = Modifier.testTag("retryCollectionsPage")) { Text(stringResource(Res.string.desktop_retry)) }
            }
        }
    }
    if (state.isCreateDialogVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(CollectionsCatalogState.Event.CreateDismissed) },
            title = { Text(stringResource(Res.string.desktop_create_collection)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(state.createTitle, { onEvent(CollectionsCatalogState.Event.CreateTitleChanged(it)) }, label = { Text(stringResource(Res.string.desktop_collection_title)) }, singleLine = true)
                    OutlinedTextField(state.createDescription, { onEvent(CollectionsCatalogState.Event.CreateDescriptionChanged(it)) }, label = { Text(stringResource(Res.string.desktop_collection_description)) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(state.isCreatePublic, { onEvent(CollectionsCatalogState.Event.CreatePublicChanged(it)) })
                        Text(stringResource(Res.string.desktop_collection_public))
                    }
                    if (state.isCreating) Text(stringResource(Res.string.desktop_collection_create_progress))
                }
            },
            confirmButton = { TextButton(onClick = { onEvent(CollectionsCatalogState.Event.CreateConfirmed) }, enabled = !state.isCreating && state.createTitle.isNotBlank()) { Text(stringResource(Res.string.desktop_collection_create_confirm)) } },
            dismissButton = { TextButton(onClick = { onEvent(CollectionsCatalogState.Event.CreateDismissed) }, enabled = !state.isCreating) { Text(stringResource(Res.string.desktop_back)) } },
        )
    }
}
