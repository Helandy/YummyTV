package su.afk.yummy.tv.feature.account.ui.tv.view.hub

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView

@Composable
internal fun AccountHubErrorItem(
    error: String,
    retryFocusRequester: FocusRequester,
    selectedTabFocusRequester: FocusRequester,
    mainMenuFocusRequester: FocusRequester?,
    belowErrorRequester: FocusRequester?,
    scope: CoroutineScope,
    onFocusSelectedTab: () -> Boolean,
    onRetry: () -> Unit,
) {
    AccountHubError(
        error = error,
        onRetry = onRetry,
        retryFocusRequester = retryFocusRequester,
        modifier = Modifier
            .tvWholeItemBringIntoView()
            .focusProperties {
                up = selectedTabFocusRequester
                mainMenuFocusRequester?.let { left = it }
                belowErrorRequester?.let { down = it }
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> onFocusSelectedTab()
                    Key.DirectionLeft -> {
                        val requester = mainMenuFocusRequester ?: return@onPreviewKeyEvent false
                        scope.launch { requestFocusUntilTimeout(requester) }
                        true
                    }

                    else -> false
                }
            },
    )
}
