package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Горизонтальная карусель для Desktop в стиле TV:
 * без навязчивой серой полосы прокрутки — вместо неё при наведении появляются
 * аккуратные полупрозрачные круглые стрелки прокрутки слева и справа.
 */
@Composable
fun DesktopHorizontalCarousel(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    horizontalSpacing: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(vertical = 4.dp),
    content: LazyListScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val canScrollBackward by remember(state) { derivedStateOf { state.canScrollBackward } }
    val canScrollForward by remember(state) { derivedStateOf { state.canScrollForward } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hoverable(interactionSource),
    ) {
        LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            contentPadding = contentPadding,
            content = content,
        )

        AnimatedVisibility(
            visible = hovered && canScrollBackward,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp),
        ) {
            DesktopCircleIconButton(
                icon = DesktopIcons.ChevronLeft,
                contentDescription = "",
                onClick = {
                    scope.launch {
                        val target = (state.firstVisibleItemIndex - 3).coerceAtLeast(0)
                        state.animateScrollToItem(target)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                size = 40.dp,
            )
        }

        AnimatedVisibility(
            visible = hovered && canScrollForward,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp),
        ) {
            DesktopCircleIconButton(
                icon = DesktopIcons.ChevronRight,
                contentDescription = "",
                onClick = {
                    scope.launch {
                        val last = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        val target = (state.firstVisibleItemIndex + 3).coerceAtMost(last)
                        state.animateScrollToItem(target)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                size = 40.dp,
            )
        }
    }
}
