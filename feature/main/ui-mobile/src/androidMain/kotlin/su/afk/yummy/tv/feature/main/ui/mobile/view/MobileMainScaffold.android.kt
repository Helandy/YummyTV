package su.afk.yummy.tv.feature.main.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalOverlay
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
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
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
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.feature.main.ui.mobile.model.MobileMenuItem

/**
 * Корневой каркас мобильного UI: на компактной ширине — нижний бар, на планшете, развёрнутом
 * складном и в широком окне — боковая рейка. [showBottomBar] и [showRail] задаются раздельно:
 * обычный бар занимает высоту контента, плавающий рисуется поверх; рейка остаётся рядом с деталями.
 */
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
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfoV2())
    val isRail = suiteType != NavigationSuiteType.NavigationBar &&
        suiteType != NavigationSuiteType.ShortNavigationBarCompact &&
        suiteType != NavigationSuiteType.ShortNavigationBarMedium
    val isVisible = if (isRail) showRail else showBottomBar
    val layout = when {
        !isVisible -> MobileNavigationLayout.Hidden
        isRail -> MobileNavigationLayout.Rail
        navigationBarStyle == MobileNavigationBarStyle.FLOATING -> MobileNavigationLayout.FloatingBottomBar
        else -> MobileNavigationLayout.BottomBar
    }

    // Состояние всегда «показан»: бар скрываем тем, что не рисуем его вовсе, и тогда место под него
    // освобождается и занимается в том же кадре, что смена экрана и [LocalMobileNavigationLayout].
    // С анимацией состояния вьюпорт списка менялся постепенно, а отступ — сразу, и LazyList зажимал
    // сохранённую прокрутку: после возврата нижние кнопки главной оставались под баром.
    val suiteState = rememberNavigationSuiteScaffoldState()

    val surface = MaterialTheme.colorScheme.surface
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    NavigationSuiteScaffoldLayout(
        navigationSuiteType = if (isRail) {
            NavigationSuiteType.NavigationRail
        } else {
            NavigationSuiteType.NavigationBar
        },
        state = suiteState,
        navigationSuite = {
            if (!isVisible || layout == MobileNavigationLayout.FloatingBottomBar) {
                Unit
            } else if (isRail) {
                MobileMainNavigationRail(
                    selectedDestination = selectedDestination,
                    menuItems = menuItems,
                    containerColor = surface,
                    onDestinationSelected = onDestinationSelected,
                )
            } else {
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
    ) {
        CompositionLocalProvider(LocalMobileNavigationLayout provides layout) {
            // Низ контента уже занят баром вместе с системным инсетом: без консьюма imePadding
            // в экранах табов отступал бы на полную высоту клавиатуры и оставлял пустую полосу.
            val barInsets = if (layout == MobileNavigationLayout.BottomBar) {
                WindowInsets.navigationBars.add(WindowInsets(bottom = MobileBottomBarDefaults.BarHeight))
            } else {
                WindowInsets(0.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
