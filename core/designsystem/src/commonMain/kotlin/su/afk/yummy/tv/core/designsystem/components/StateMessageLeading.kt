package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp

@Composable
internal expect fun StateMessageLeading(
    icon: ImageVector,
    iconSize: Dp,
    isEmptyState: Boolean,
)
