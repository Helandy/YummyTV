package su.afk.yummy.tv.feature.home.ui.tv.view.carousel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.ui.tv.view.HeroBannerPage

@Composable
internal fun HomeCarouselSingleBanner(
    item: HomeFeedItem,
    sectionKey: String,
    mainMenuFocusRequester: FocusRequester?,
    rowFocusRequester: FocusRequester?,
    rowIsFocused: Boolean,
    upFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onItemSelected: (sectionId: String, item: HomeFeedItem) -> Unit,
    onCarouselFocused: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TvScreenPadding.Horizontal)
            .clip(RoundedCornerShape(12.dp))
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        mainMenuFocusRequester?.requestFocus()
                        mainMenuFocusRequester != null
                    }

                    Key.DirectionRight -> true

                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        onItemSelected(sectionKey, item)
                        true
                    }

                    Key.DirectionUp -> {
                        onMoveUp?.invoke()
                        onMoveUp != null
                    }

                    Key.DirectionDown -> {
                        onMoveDown?.invoke()
                        onMoveDown != null
                    }

                    else -> false
                }
            },
    ) {
        HeroBannerPage(
            item = item,
            onClick = { onItemSelected(sectionKey, item) },
            focusRequester = rowFocusRequester ?: focusRequester,
            upFocusRequester = upFocusRequester,
            downFocusRequester = downFocusRequester,
            forceFocused = rowIsFocused,
            onMoveLeft = { mainMenuFocusRequester?.requestFocus() },
            onMoveRight = {},
            onFocused = onCarouselFocused,
        )
    }
}
