package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalEmptyIllustration
import su.afk.yummy.tv.core.designsystem.seasonal.rememberSeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme

@Composable
internal actual fun StateMessageLeading(
    icon: ImageVector,
    iconSize: Dp,
    isEmptyState: Boolean,
) {
    if (isEmptyState && rememberSeasonalTheme() == SeasonalTheme.HALLOWEEN) {
        SeasonalEmptyIllustration(Modifier.size(iconSize * 2))
    } else {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = .72f),
            modifier = Modifier.size(iconSize),
        )
    }
}
