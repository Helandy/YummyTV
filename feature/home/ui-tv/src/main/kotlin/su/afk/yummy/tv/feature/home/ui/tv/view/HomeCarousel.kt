package su.afk.yummy.tv.feature.home.ui.tv.view

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.TvFocusOverlay
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.ui.tv.view.carousel.HomeCarouselEffects
import su.afk.yummy.tv.feature.home.ui.tv.view.carousel.HomeCarouselSingleBanner
import su.afk.yummy.tv.feature.home.ui.tv.view.carousel.homeCarouselKeyNavigation

@Composable
internal fun HomeCarousel(
    items: List<HomeFeedItem>,
    onItemSelected: (sectionId: String, item: HomeFeedItem) -> Unit,
    sectionKey: String,
    modifier: Modifier = Modifier,
    rowFocusRequester: FocusRequester? = null,
    rowIsFocused: Boolean = false,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    onCarouselFocused: () -> Unit = {},
    onCarouselFocusSettled: () -> Unit = {},
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current

    if (items.size == 1) {
        HomeCarouselSingleBanner(
            item = items[0],
            sectionKey = sectionKey,
            mainMenuFocusRequester = mainMenuFocusRequester,
            rowFocusRequester = rowFocusRequester,
            rowIsFocused = rowIsFocused,
            upFocusRequester = upFocusRequester,
            downFocusRequester = downFocusRequester,
            onItemSelected = onItemSelected,
            onCarouselFocused = onCarouselFocused,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            modifier = modifier,
        )
        return
    }

    val pagerState = rememberPagerState { items.size }
    val scope = rememberCoroutineScope()
    var isCarouselFocused by remember { mutableStateOf(false) }
    var pageHasFocus by remember { mutableStateOf(false) }
    var showCarouselFocus by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    var lastFocusedPage by rememberSaveable { mutableIntStateOf(0) }
    val pageRequesters = remember(items.size) { List(items.size) { FocusRequester() } }

    fun notifyPageFocused(page: Int) {
        lastFocusedPage = page.coerceIn(0, items.lastIndex)
    }

    fun navigateToPage(targetPage: Int) {
        isCarouselFocused = true
        showCarouselFocus = true
        scope.launch {
            onCarouselFocused()
            pagerState.animateScrollToPage(targetPage)
            notifyPageFocused(targetPage)
            onCarouselFocused()
        }
    }

    fun moveToPreviousPage() {
        if (pagerState.isScrollInProgress) return
        if (pagerState.currentPage == 0) {
            showCarouselFocus = false
            mainMenuFocusRequester?.requestFocus()
            return
        }
        navigateToPage(pagerState.currentPage - 1)
    }

    fun moveToNextPage() {
        if (pagerState.isScrollInProgress) return
        val nextPage = if (pagerState.currentPage == items.lastIndex) 0 else pagerState.currentPage + 1
        navigateToPage(nextPage)
    }

    suspend fun requestPageFocus(page: Int) {
        val target = page.coerceIn(0, items.lastIndex)
        if (target != pagerState.currentPage) pagerState.scrollToPage(target)
        requestFocusUntilTimeout(pageRequesters[target])
        showCarouselFocus = true
        notifyPageFocused(target)
    }

    HomeCarouselEffects(
        pagerState = pagerState,
        itemCount = items.size,
        isCarouselFocused = isCarouselFocused,
        isRestoringFocus = isRestoringFocus,
        pageHasFocus = pageHasFocus,
        rowIsFocused = rowIsFocused,
        onCarouselFocused = onCarouselFocused,
        onRequestPageFocus = ::requestPageFocus,
        onCarouselFocusSettled = onCarouselFocusSettled,
    )

    val isActiveFocus = rowIsFocused || showCarouselFocus || isCarouselFocused
    val fallbackRequester = pageRequesters.getOrNull(lastFocusedPage.coerceIn(0, items.lastIndex))
        ?: rowFocusRequester
        ?: FocusRequester.Default

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TvScreenPadding.Horizontal)
            .clip(RoundedCornerShape(12.dp))
            .homeCarouselKeyNavigation(
                onMovePrevious = ::moveToPreviousPage,
                onMoveNext = ::moveToNextPage,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onHideFocus = { showCarouselFocus = false },
                onSelectCurrent = {
                    val page = pagerState.currentPage.coerceIn(0, items.lastIndex)
                    notifyPageFocused(page)
                    onItemSelected(sectionKey, items[page])
                },
            )
            .then(if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .tvFocusRestorer(fallback = fallbackRequester)
            .focusable()
            .focusProperties {
                upFocusRequester?.let { up = it }
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                downFocusRequester?.let { down = it }
            }
            .onFocusChanged { state ->
                val hadFocus = isCarouselFocused
                isCarouselFocused = state.hasFocus
                if (state.hasFocus && !hadFocus) {
                    onCarouselFocused()
                    isRestoringFocus = true
                    scope.launch {
                        requestPageFocus(lastFocusedPage)
                        onCarouselFocusSettled()
                        isRestoringFocus = false
                    }
                } else if (!state.hasFocus) {
                    isRestoringFocus = false
                }
            },
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val item = items[page]
            HeroBannerPage(
                item = item,
                onClick = { onItemSelected(sectionKey, item) },
                focusRequester = pageRequesters[page],
                upFocusRequester = upFocusRequester,
                downFocusRequester = downFocusRequester,
                forceFocused = page == pagerState.currentPage && isActiveFocus,
                onMoveLeft = ::moveToPreviousPage,
                onMoveRight = ::moveToNextPage,
                onFocused = {
                    pageHasFocus = true
                    showCarouselFocus = true
                    onCarouselFocused()
                    notifyPageFocused(page)
                },
                onFocusChanged = { focused ->
                    pageHasFocus = focused
                    if (focused) showCarouselFocus = true
                },
            )
        }

        TvFocusOverlay(
            focused = isActiveFocus,
            modifier = Modifier
                .zIndex(1f)
                .fillMaxSize()
                .padding(2.dp),
        )
    }
}
