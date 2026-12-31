package su.afk.yummy.tv.feature.library.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyListKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.library.model.WatchHistoryEntry
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_history_empty
import su.afk.yummy.tv.feature.library.resources.library_history_error
import su.afk.yummy.tv.feature.library.resources.library_history_sign_in
import su.afk.yummy.tv.feature.library.ui.tv.utils.historyFocusKeys
import su.afk.yummy.tv.feature.library.ui.tv.view.history.LibraryTvHistoryCard
import su.afk.yummy.tv.feature.library.utils.historyProgressKey

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun LibraryTvHistoryPage(
    history: Flow<PagingData<WatchHistoryEntry>>,
    localProgress: ImmutableMap<String, AnimeWatchProgress>,
    isSignedIn: Boolean,
    gridFocusRequester: FocusRequester,
    focusStateKey: String,
    onEntrySelected: (WatchHistoryEntry) -> Unit,
    onDetailsSelected: (WatchHistoryEntry) -> Unit,
    /** Есть ли в списке карточки, на которые можно поставить фокус (пока грузится — нет). */
    onHasFocusableItemsChanged: (Boolean) -> Unit = {},
) {
    if (!isSignedIn) {
        LaunchedEffect(Unit) { onHasFocusableItemsChanged(false) }
        HistoryMessage(stringResource(Res.string.library_history_sign_in), icon = Icons.Filled.Lock)
        return
    }
    val items = history.collectAsLazyPagingItems()
    // Состояние списка поднято выше when: ветка Loading при возврате на экран не должна сбрасывать скролл.
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val entries = items.itemSnapshotList.items
    val keys = remember(entries) { entries.historyFocusKeys() }
    val hasFocusableItems = keys.isNotEmpty() && items.loadState.refresh !is LoadState.Loading
    LaunchedEffect(hasFocusableItems) { onHasFocusableItemsChanged(hasFocusableItems) }
    val itemFocusRequesters = remember(keys) { keys.associateWith { FocusRequester() } }
    val focusRestoreState = rememberTvLazyFocusRestoreState<String>(focusStateKey)
    val restoreTargetFocusRequester = focusRestoreState.savedKey?.let(itemFocusRequesters::get)
        ?: keys.firstOrNull()?.let(itemFocusRequesters::get)
        ?: gridFocusRequester
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }
    var pendingRestoreFocusKey by remember { mutableStateOf<String?>(null) }
    var restoreFocusRequestToken by remember { mutableIntStateOf(0) }
    var handledRestoreFocusRequestToken by remember { mutableIntStateOf(0) }

    fun launchHistoryFocusRestore(): Job {
        pendingRestoreFocusKey = focusRestoreState.savedKey
        return launchTvLazyListKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = keys,
            listState = listState,
            itemFocusRequesters = itemFocusRequesters,
            fallbackFocusRequester = restoreTargetFocusRequester,
            onRestoreFinished = { pendingRestoreFocusKey = null },
        )
    }

    DisposableEffect(Unit) {
        onDispose { restoreFocusJob?.cancel() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) restoreFocusRequestToken += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Единственный владелец восстановления по возврату на экран: страница, а не LibraryTvScreen.
    // Ждём непустой список — на возврате кэш пагинации доезжает не в первом же кадре.
    LaunchedEffect(keys, restoreFocusRequestToken) {
        if (restoreFocusRequestToken == handledRestoreFocusRequestToken || keys.isEmpty()) return@LaunchedEffect
        handledRestoreFocusRequestToken = restoreFocusRequestToken
        if (focusRestoreState.savedKey != null) {
            restoreFocusJob = launchHistoryFocusRestore()
        }
    }

    when {
        items.loadState.refresh is LoadState.Loading -> HistoryMessage(null, true)
        items.loadState.refresh is LoadState.Error -> HistoryMessage(
            stringResource(Res.string.library_history_error),
            icon = Icons.Filled.Warning,
        )

        items.itemCount == 0 -> HistoryMessage(stringResource(Res.string.library_history_empty))
        else -> LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(gridFocusRequester)
                .tvFocusRestorer(
                    fallback = restoreTargetFocusRequester,
                    enabled = keys.isNotEmpty(),
                )
                .focusProperties {
                    onEnter = { restoreFocusJob = launchHistoryFocusRestore() }
                },
            contentPadding = PaddingValues(32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items.itemCount,
                // Тот же ключ, что и у восстановления фокуса: иначе сверка по itemInfo.key
                // в launchTvLazyListKeyFocusRestore никогда не совпадает.
                key = { index -> keys.getOrNull(index) ?: lazyKey("history", null, index) },
            ) { index ->
                items.getOrNull(index)?.let { entry ->
                    val entryKey = keys.getOrNull(index)
                    // Реквестер на строку обязателен: без него карточка отрисуется пустой.
                    val fallbackFocusRequester = remember(index) { FocusRequester() }
                    val cardFocusRequester = entryKey?.let(itemFocusRequesters::get) ?: fallbackFocusRequester
                    LibraryTvHistoryCard(
                        entry = entry,
                        progress = localProgress[entry.historyProgressKey],
                        cardFocusRequester = cardFocusRequester,
                        onFocused = {
                            if (entryKey == null) return@LibraryTvHistoryCard
                            val restoreKey = pendingRestoreFocusKey
                            // Пока идёт восстановление, промежуточные фокусы не должны затирать цель.
                            // Но если цели в списке уже нет, ждать её бессмысленно.
                            val restoreUnreachable = restoreKey != null && restoreKey !in keys
                            if (restoreKey == null || restoreKey == entryKey || restoreUnreachable) {
                                focusRestoreState.onItemFocused(entryKey, index)
                                pendingRestoreFocusKey = null
                            }
                        },
                        onClick = { onEntrySelected(entry) },
                        onDetailsClick = { onDetailsSelected(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryMessage(
    text: String?,
    loading: Boolean = false,
    icon: ImageVector = Icons.Filled.Info,
) {
    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            YummyLoadingIndicator()
        }
    } else {
        TvStateMessage(title = text.orEmpty(), icon = icon)
    }
}
