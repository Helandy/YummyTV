package su.afk.yummy.tv.feature.account.ui.tv.view.common

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalFullscreenLoader

/**
 * Полноэкранный блокирующий оверлей загрузки при входе или переключении аккаунта на TV:
 * перехватывает фокус и все клавиши пульта, чтобы пользователь не ушёл с экрана в процессе входа.
 */
@Composable
internal fun AccountBusyOverlay(
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        requestFocusUntilTimeout(focusRequester)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .testTag("tv_account_busy_overlay")
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { true }
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        SeasonalFullscreenLoader(modifier = Modifier.size(56.dp))
    }
}
