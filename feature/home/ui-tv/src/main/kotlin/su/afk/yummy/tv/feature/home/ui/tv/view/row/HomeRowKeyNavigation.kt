package su.afk.yummy.tv.feature.home.ui.tv.view.row

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

internal fun Modifier.homeTvRowKeyNavigation(
    resolveFocusedIndex: () -> Int,
    mainMenuFocusRequester: FocusRequester?,
    onCancelPendingFocusMove: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
): Modifier = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (event.key) {
        Key.DirectionLeft -> {
            if (resolveFocusedIndex() <= 0) {
                onCancelPendingFocusMove()
                mainMenuFocusRequester?.requestFocus()
                mainMenuFocusRequester != null
            } else {
                false
            }
        }

        Key.DirectionUp -> {
            onCancelPendingFocusMove()
            onMoveUp?.invoke()
            onMoveUp != null
        }

        Key.DirectionDown -> {
            onCancelPendingFocusMove()
            onMoveDown?.invoke()
            onMoveDown != null
        }

        else -> false
    }
}
