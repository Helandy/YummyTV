package su.afk.yummy.tv.feature.library.ui.mobile

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.MobileSwipeableTabsPager
import su.afk.yummy.tv.core.designsystem.mobile.rememberMobileHideOnScrollState
import su.afk.yummy.tv.core.designsystem.mobile.rememberMobileSwipeableTabsState
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.ui.mobile.model.PendingLibraryMobileRemoval
import su.afk.yummy.tv.feature.library.ui.mobile.utils.mobileTabItemCount
import su.afk.yummy.tv.feature.library.ui.mobile.utils.toLibraryMobilePage
import su.afk.yummy.tv.feature.library.ui.mobile.utils.toLibraryMobileTab
import su.afk.yummy.tv.feature.library.ui.mobile.view.LibraryMobilePage
import su.afk.yummy.tv.feature.library.ui.mobile.view.LibraryMobileRemoveConfirmDialog
import su.afk.yummy.tv.feature.library.ui.mobile.view.LibraryMobileSortRow
import su.afk.yummy.tv.feature.library.ui.mobile.view.LibraryMobileTabs
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_remove_success

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun LibraryMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        LibraryMobileScreen(LibraryState.State(), emptyFlow()) {}
    }

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun LibraryMobileScreen(
    state: LibraryState.State,
    effect: Flow<LibraryState.Effect>,
    onEvent: (LibraryState.Event) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    val itemRemovedText = stringResource(Res.string.library_remove_success)
    val tabs = state.tabs
    // При смене порядка вкладок страницы пейджера меняют смысл, поэтому состояние создаётся заново.
    val tabsState = key(tabs) {
        rememberMobileSwipeableTabsState(
            selectedPage = state.selectedTab.toLibraryMobilePage(tabs),
            pageCount = tabs.size,
            onPageSelected = { page ->
                val selectedTab = page.toLibraryMobileTab(tabs)
                if (selectedTab != state.selectedTab) {
                    onEvent(LibraryState.Event.TabSelected(selectedTab))
                }
            },
        )
    }
    // Состояние скролла держим на экране, а не внутри страницы пейджера: иначе позиция теряется,
    // когда страница выходит за пределы окна композиции, и её нельзя сбросить извне.
    val listStates = tabs.associateWith { tab ->
        rememberSaveable(key = "library_list_${tab.name}", saver = LazyListState.Saver) {
            LazyListState()
        }
    }
    // Строка сортировки прячется при скролле списка вниз и возвращается при скролле вверх.
    val headerScroll = rememberMobileHideOnScrollState()
    LaunchedEffect(tabsState.currentPage) { headerScroll.show() }
    var pendingRemoval by remember { mutableStateOf<PendingLibraryMobileRemoval?>(null) }
    // Индикатор жеста — только для обновления, начатого пользователем, а не при возврате на экран.
    var isPullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state.isRemoteLoading) {
        if (!state.isRemoteLoading) isPullRefreshing = false
    }
    var pendingSortScroll by remember {
        mutableStateOf<Pair<LibrarySort, LibrarySortDirection>?>(null)
    }
    val tabCounts = remember(
        tabs,
        state.continueWatching,
        state.items,
    ) {
        tabs.associateWith { tab -> state.mobileTabItemCount(tab) }
    }

    effect.collectAsEffect { event ->
        when (event) {
            LibraryState.Effect.ItemRemoved -> {
                Toast.makeText(context, itemRemovedText, Toast.LENGTH_SHORT).show()
            }

            is LibraryState.Effect.ShowToast -> {
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentOnEvent(LibraryState.Event.ScreenResumed)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    pendingRemoval?.let { removal ->
        LibraryMobileRemoveConfirmDialog(
            title = removal.title,
            listTitle = removal.listTitle,
            onConfirm = {
                onEvent(removal.event())
                pendingRemoval = null
            },
            onDismiss = { pendingRemoval = null },
        )
    }

    // Пересортировка меняет только порядок при тех же ключах, поэтому LazyColumn удерживает в
    // видимой области прежний тайтл — список «прыгает» в середину. Возвращаем его в начало, но
    // только когда новая сортировка уже доехала из DataStore: скролл до перестроения списка
    // затирается той же привязкой по ключу.
    LaunchedEffect(pendingSortScroll, state.sort, state.sortDirection, state.tabItems) {
        val target = pendingSortScroll ?: return@LaunchedEffect
        if (state.sort != target.first || state.sortDirection != target.second) {
            return@LaunchedEffect
        }
        headerScroll.show()
        listStates[tabsState.currentPage.toLibraryMobileTab(tabs)]?.scrollToItem(0)
        pendingSortScroll = null
    }

    BaseScreen(
        isScroll = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(headerScroll.nestedScrollConnection),
        ) {
            LibraryMobileTabs(
                tabs = tabs,
                selectedTab = state.selectedTab,
                tabCounts = tabCounts,
                onSelected = { tab -> tabsState.selectPage(tab.toLibraryMobilePage(tabs)) },
                transition = tabsState::tabTransition,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp),
            )

            if (tabsState.currentPage.toLibraryMobileTab(tabs).hasSort) {
                AnimatedVisibility(visible = headerScroll.isVisible) {
                    LibraryMobileSortRow(
                        sort = state.sort,
                        direction = state.sortDirection,
                        onSortSelected = { sort ->
                            onEvent(LibraryState.Event.SortSelected(sort))
                            pendingSortScroll = sort to state.sortDirection
                        },
                        onDirectionToggled = {
                            onEvent(LibraryState.Event.SortDirectionToggled)
                            pendingSortScroll = state.sort to state.sortDirection.toggled()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 3.dp),
                    )
                }
            }

            MobileSwipeableTabsPager(
                state = tabsState,
                key = { page -> page.toLibraryMobileTab(tabs) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
            ) { page ->
                val tab = page.toLibraryMobileTab(tabs)
                // История — пагинация со своим источником, гостю обновлять с сервера нечего.
                val canPullRefresh = state.isSignedIn && tab != LibraryTab.HISTORY
                PullToRefreshBox(
                    isRefreshing = isPullRefreshing,
                    onRefresh = {
                        isPullRefreshing = true
                        onEvent(LibraryState.Event.RefreshRequested)
                    },
                    enabled = canPullRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LibraryMobilePage(
                        tab = tab,
                        state = state,
                        listState = listStates.getValue(tab),
                        onEvent = onEvent,
                        onRemovalRequested = { pendingRemoval = it },
                    )
                }
            }
        }
    }
}
