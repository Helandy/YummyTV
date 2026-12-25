package su.afk.yummy.tv.core.designsystem.mobile.state

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.motion.rememberStateChangeFade
import su.afk.yummy.tv.core.designsystem.motion.stateChangeFade
import su.afk.yummy.tv.core.designsystem.ui.resources.Res
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.empty_screen

@Composable
fun MobileStateContent(
    isLoading: Boolean,
    error: String?,
    onRetry: (() -> Unit)? = null,
    empty: Boolean = false,
    emptyText: String = stringResource(Res.string.empty_screen),
    emptyDescription: String? = null,
    emptyIcon: ImageVector = Icons.Filled.Info,
    content: @Composable () -> Unit,
) {
    val kind = when {
        isLoading -> MobileStateKind.Loading
        error != null -> MobileStateKind.Error
        empty -> MobileStateKind.Empty
        else -> MobileStateKind.Content
    }
    val fade = rememberStateChangeFade(kind)
    Box(Modifier.fillMaxSize().stateChangeFade(fade)) {
        when (kind) {
            MobileStateKind.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                YummyLoadingIndicator()
            }

            MobileStateKind.Error -> MobileMessage(
                title = error.orEmpty(),
                actionLabel = if (onRetry != null) stringResource(Res.string.common_retry) else null,
                onAction = onRetry,
            )

            MobileStateKind.Empty ->
                MobileMessage(title = emptyText, description = emptyDescription, icon = emptyIcon)

            MobileStateKind.Content -> content()
        }
    }
}

private enum class MobileStateKind { Loading, Error, Empty, Content }
