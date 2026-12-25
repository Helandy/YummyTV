package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
expect fun LogoBadge(
    logoRes: Int?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    fallbackIcon: ImageVector = Icons.Filled.PlayCircle,
)
