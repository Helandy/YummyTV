@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage

/** Компактная центрированная ошибка хаба аккаунта с кнопкой «Повторить». */
@Composable
internal fun AccountHubError(
    error: String?,
    onRetry: (() -> Unit)? = null,
    retryFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    if (error == null) return
    TvStateMessage(
        title = error,
        icon = Icons.Filled.Warning,
        onRetry = onRetry,
        retryFocusRequester = retryFocusRequester,
        fillMaxSize = false,
        modifier = modifier,
    )
}
