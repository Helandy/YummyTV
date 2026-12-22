package su.afk.yummy.tv.feature.main.ui.tv.model

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.navigation.root.RootTab

data class TvMenuItem(
    val titleRes: StringResource,
    val destination: RootTab,
    val icon: ImageVector? = null,
)
