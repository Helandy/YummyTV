package su.afk.yummy.tv.feature.home.ui.tv.view.carousel

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun HomeCarouselEffects(
    pagerState: PagerState,
    itemCount: Int,
    isCarouselFocused: Boolean,
    isRestoringFocus: Boolean,
    pageHasFocus: Boolean,
    rowIsFocused: Boolean,
    onCarouselFocused: () -> Unit,
    onRequestPageFocus: suspend (Int) -> Unit,
    onCarouselFocusSettled: () -> Unit,
) {
    // After page settles and carousel still focused — move focus to the new page's content
    LaunchedEffect(pagerState.currentPage, isCarouselFocused, isRestoringFocus) {
        if (isCarouselFocused && !isRestoringFocus) {
            onCarouselFocused()
            onRequestPageFocus(pagerState.currentPage)
            onCarouselFocusSettled()
        }
    }

    LaunchedEffect(isCarouselFocused, pageHasFocus, rowIsFocused) {
        if (isCarouselFocused || pageHasFocus || rowIsFocused) return@LaunchedEffect
        while (true) {
            delay(5.seconds)
            if (!pagerState.isScrollInProgress && !pageHasFocus && !rowIsFocused) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % itemCount)
            }
        }
    }
}

internal fun Modifier.homeCarouselKeyNavigation(
    onMovePrevious: () -> Unit,
    onMoveNext: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onSelectCurrent: () -> Unit,
    onHideFocus: () -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (event.key) {
        Key.DirectionLeft -> {
            onMovePrevious()
            true
        }

        Key.DirectionRight -> {
            onMoveNext()
            true
        }

        Key.DirectionUp -> {
            onHideFocus()
            onMoveUp?.invoke()
            onMoveUp != null
        }

        Key.DirectionDown -> {
            onHideFocus()
            onMoveDown?.invoke()
            onMoveDown != null
        }

        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
            onSelectCurrent()
            true
        }

        else -> false
    }
}
