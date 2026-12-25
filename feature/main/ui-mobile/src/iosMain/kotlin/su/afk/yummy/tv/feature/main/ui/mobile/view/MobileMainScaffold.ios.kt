package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.GlobalToastOverlay
import su.afk.yummy.tv.core.designsystem.mobile.bar.LocalMobileBottomBarUpFocusRequester
import su.afk.yummy.tv.core.designsystem.mobile.bar.LocalMobileNavigationLayout
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileNavigationLayout
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalOverlay
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.feature.main.ui.mobile.model.MobileMenuItem

@Composable
internal actual fun <T> MobileMainScaffold(
    selectedDestination: T,
    navigationBarStyle: MobileNavigationBarStyle,
    menuItems: List<MobileMenuItem<T>>,
    showBottomBar: Boolean,
    showRail: Boolean,
    onDestinationSelected: (T) -> Unit,
    toastMessage: String?,
    showSeasonalOverlay: Boolean,
    content: @Composable () -> Unit,
) {
    val bottomBarUpFocusRequester = LocalMobileBottomBarUpFocusRequester.current
    val layout = when {
        !showBottomBar -> MobileNavigationLayout.Hidden
        navigationBarStyle == MobileNavigationBarStyle.FLOATING -> MobileNavigationLayout.FloatingBottomBar
        else -> MobileNavigationLayout.BottomBar
    }
    val surface = MaterialTheme.colorScheme.surface
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            if (layout == MobileNavigationLayout.BottomBar) {
                MobileMainNavigationBar(
                    selectedDestination = selectedDestination,
                    style = navigationBarStyle,
                    menuItems = menuItems,
                    containerColor = surface,
                    upFocusRequester = bottomBarUpFocusRequester,
                    onDestinationSelected = onDestinationSelected,
                )
            }
        },
    ) { innerPadding ->
        CompositionLocalProvider(LocalMobileNavigationLayout provides layout) {
            val barInsets = if (layout == MobileNavigationLayout.BottomBar) {
                WindowInsets.navigationBars.add(WindowInsets(bottom = MobileBottomBarDefaults.BarHeight))
            } else {
                WindowInsets(0.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .consumeWindowInsets(barInsets)
                    .background(MaterialTheme.colorScheme.background),
            ) {
                content()
                if (showSeasonalOverlay) SeasonalOverlay()
                if (layout == MobileNavigationLayout.FloatingBottomBar && !isImeVisible) {
                    MobileFloatingNavigationBar(
                        selectedDestination = selectedDestination,
                        menuItems = menuItems,
                        upFocusRequester = bottomBarUpFocusRequester,
                        onDestinationSelected = onDestinationSelected,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
                GlobalToastOverlay(
                    text = toastMessage,
                    modifier = Modifier.padding(bottom = MobileBottomBarDefaults.contentBottomPadding),
                )
            }
        }
    }
}
