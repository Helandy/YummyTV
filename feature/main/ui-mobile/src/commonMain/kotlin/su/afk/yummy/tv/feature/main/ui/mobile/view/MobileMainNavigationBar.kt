package su.afk.yummy.tv.feature.main.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.seasonal.seasonalNavigationBarItemColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.input.clickablePointer
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.onboarding.onboardingTarget
import su.afk.yummy.tv.feature.main.ui.mobile.utils.mobileMainTabTargetId
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalBarDecoration
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.feature.main.ui.mobile.model.MobileMenuItem

@Composable
internal fun <T> MobileMainNavigationBar(
    selectedDestination: T,
    style: MobileNavigationBarStyle,
    menuItems: List<MobileMenuItem<T>>,
    containerColor: Color,
    upFocusRequester: FocusRequester?,
    onDestinationSelected: (T) -> Unit,
) {
    if (style == MobileNavigationBarStyle.FLOATING) {
        MobileFloatingNavigationBar(selectedDestination, menuItems, upFocusRequester, onDestinationSelected)
        return
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .navigationBarsPadding(),
    ) {
        NavigationBar(
            modifier = Modifier.height(MobileBottomBarDefaults.BarHeight),
            containerColor = containerColor,
            windowInsets = WindowInsets(0.dp),
        ) {
            val itemColors = seasonalNavigationBarItemColors()
            menuItems.forEach { item ->
                val selected = item.destination == selectedDestination
                NavigationBarItem(
                    modifier = Modifier
                        .testTag("main_tab")
                        .onboardingTarget(mobileMainTabTargetId(item.destination))
                        .clickablePointer()
                        .focusProperties {
                            upFocusRequester?.takeIf { selected }?.let { up = it }
                        },
                    selected = selected,
                    colors = itemColors,
                    onClick = { onDestinationSelected(item.destination) },
                    icon = { MobileMainNavigationIcon(item, selected) },
                )
            }
        }
        SeasonalBarDecoration(Modifier.align(Alignment.TopCenter))
    }
}
