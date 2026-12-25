package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.feature.main.ui.mobile.model.MobileMenuItem

@Composable
internal expect fun <T> MobileMainScaffold(
    selectedDestination: T,
    navigationBarStyle: MobileNavigationBarStyle,
    menuItems: List<MobileMenuItem<T>>,
    showBottomBar: Boolean,
    showRail: Boolean,
    onDestinationSelected: (T) -> Unit,
    toastMessage: String?,
    showSeasonalOverlay: Boolean = true,
    content: @Composable () -> Unit,
)
